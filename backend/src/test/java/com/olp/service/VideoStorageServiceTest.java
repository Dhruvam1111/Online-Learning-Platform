package com.olp.service;

import com.olp.service.storage.ObjectStorageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class VideoStorageServiceTest {
    @TempDir Path root;
    private ByteArrayInputStream bytes(String text) {
        return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
    }
    private Path session(String id) { return root.resolve("videos/temp").resolve(id); }

    @Test void createsDirectoriesAndListsMissingSession() {
        VideoStorageService service = new VideoStorageService(root.toString());
        assertTrue(Files.isDirectory(root.resolve("videos/temp")));
        assertEquals(List.of(), service.getUploadedChunkIndices("absent"));
        service.cleanSession("absent");
    }
    @Test void savesReplacesAndSortsChunks() throws Exception {
        VideoStorageService service = new VideoStorageService(root.toString());
        assertEquals(3L, service.saveChunk("u", 2, bytes("abc")));
        service.initSession("u");
        assertEquals(1L, service.saveChunk("u", 0, bytes("x")));
        assertEquals(2L, service.saveChunk("u", 2, bytes("yz")));
        Files.writeString(session("u").resolve("chunk_invalid.part"), "ignored");
        assertEquals(List.of(0, 2), service.getUploadedChunkIndices("u"));
        assertEquals("yz", Files.readString(session("u").resolve("chunk_00002.part")));
    }
    @Test void assemblesInOrderSanitizesNameAndCleansChunks() throws Exception {
        VideoStorageService service = new VideoStorageService(root.toString());
        service.saveChunk("u", 1, bytes("world"));
        service.saveChunk("u", 0, bytes("hello "));
        Path result = Path.of(service.assembleChunks("u", "my video.mp4", 2));
        assertEquals("u_my_video.mp4", result.getFileName().toString());
        assertEquals("hello world", Files.readString(result));
        assertFalse(Files.exists(session("u")));
    }
    @Test void missingChunkReportsIndexAndPreservesSession() throws Exception {
        VideoStorageService service = new VideoStorageService(root.toString());
        service.saveChunk("u", 0, bytes("part"));
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> service.assembleChunks("u", "video.mp4", 2));
        assertTrue(ex.getMessage().contains("Missing expected chunk: 1"));
        assertTrue(Files.exists(session("u")));
    }
    @Test void uploadsAssembledBytesToObjectStorage() throws Exception {
        ObjectStorageService storage = mock(ObjectStorageService.class);
        when(storage.upload(eq("videos/u_video.mp4"), any(InputStream.class), eq(3L), eq("video/mp4")))
                .thenAnswer(call -> {
                    InputStream stream = call.getArgument(1);
                    assertArrayEquals(new byte[]{97,98,99}, stream.readAllBytes());
                    return "videos/u_video.mp4";
                });
        VideoStorageService service = new VideoStorageService(root.toString(), storage);
        service.saveChunk("u", 0, bytes("abc"));
        assertEquals("abc", Files.readString(Path.of(service.assembleChunks("u", "video.mp4", 1))));
        verify(storage).upload(eq("videos/u_video.mp4"), any(InputStream.class), eq(3L), eq("video/mp4"));
    }
    @Test void cloudFailurePreservesLocalVideo() throws Exception {
        ObjectStorageService storage = mock(ObjectStorageService.class);
        when(storage.upload(anyString(), any(InputStream.class), anyLong(), anyString()))
                .thenThrow(new IllegalStateException("offline"));
        VideoStorageService service = new VideoStorageService(root.toString(), storage);
        service.saveChunk("u", 0, bytes("abc"));
        assertEquals("abc", Files.readString(Path.of(service.assembleChunks("u", "video.mp4", 1))));
        assertFalse(Files.exists(session("u")));
    }
    @Test void handlesNonDirectoryPaths() throws Exception {
        VideoStorageService service = new VideoStorageService(root.toString());
        Files.writeString(session("file"), "not a directory");
        assertEquals(List.of(), service.getUploadedChunkIndices("file"));
        assertDoesNotThrow(() -> service.cleanSession("file"));
        assertTrue(Files.isRegularFile(session("file")));
    }
    @Test void initializationFailureIsHandled() throws Exception {
        Path file = Files.writeString(root.resolve("file"), "not a directory");
        assertDoesNotThrow(() -> new VideoStorageService(file.toString()));
        assertTrue(Files.isRegularFile(file));
    }
}
