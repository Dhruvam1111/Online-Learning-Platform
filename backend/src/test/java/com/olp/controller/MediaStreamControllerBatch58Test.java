package com.olp.controller;

import com.olp.entity.VideoUpload;
import com.olp.repository.VideoUploadRepository;
import com.olp.service.storage.ObjectStorageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.web.server.ResponseStatusException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MediaStreamControllerBatch58Test {
    private final ObjectStorageService storage = mock(ObjectStorageService.class);
    private final VideoUploadRepository uploads = mock(VideoUploadRepository.class);
    private final MediaStreamController controller = new MediaStreamController(storage, uploads);
    @ParameterizedTest @CsvSource({"manifest.mpd,application/dash+xml","segment.m4s,video/iso.segment"})
    void storedDashReturnsCorrectMimeType(String name,String mime) {
        String key = "media/dash/u1/" + name;
        ByteArrayResource data = new ByteArrayResource(new byte[]{1});
        when(storage.exists(key)).thenReturn(true);
        when(storage.loadAsResource(key)).thenReturn(data);
        var response = controller.streamDash("u1",name);
        assertEquals(mime,response.getHeaders().getContentType().toString());
        assertEquals("bytes",response.getHeaders().getFirst(HttpHeaders.ACCEPT_RANGES));
        assertSame(data,response.getBody());
        verifyNoInteractions(uploads);
    }
    @Test void storedHlsSegmentUsesVideoMimeType() {
        String key = "media/hls/u1/segment.ts";
        ByteArrayResource data = new ByteArrayResource(new byte[]{1});
        when(storage.exists(key)).thenReturn(true);
        when(storage.loadAsResource(key)).thenReturn(data);
        var response = controller.streamHls("u1","segment.ts");
        assertTrue("video/MP2T".equalsIgnoreCase(response.getHeaders().getContentType().toString()));
        assertSame(data,response.getBody());
    }
    @Test void missingDashUploadReturns404() {
        assertEquals(404,assertThrows(ResponseStatusException.class, () -> controller.streamDash("missing","manifest.mpd")).getStatusCode().value());
    }
    @Test void missingSegmentsForKnownUploadReturn404() {
        when(uploads.findById("u1")).thenReturn(Optional.of(mock(VideoUpload.class)));
        assertEquals(404,assertThrows(ResponseStatusException.class, () -> controller.streamDash("u1","segment.m4s")).getStatusCode().value());
        assertEquals(404,assertThrows(ResponseStatusException.class, () -> controller.streamHls("u1","segment.ts")).getStatusCode().value());
    }
    @Test void hlsVariantPlaylistIsGeneratedAndStored() throws Exception {
        when(uploads.findById("u1")).thenReturn(Optional.of(mock(VideoUpload.class)));
        var result = controller.streamHls("u1","stream_720p.m3u8");
        try (InputStream in = result.getBody().getInputStream()) {
            String playlist = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(playlist.startsWith("#EXTM3U"));
            assertTrue(playlist.contains("segment_000.ts"));
        }
        verify(storage).upload(eq("media/hls/u1/stream_720p.m3u8"),any(InputStream.class),anyLong(),eq("application/vnd.apple.mpegurl"));
    }
}
