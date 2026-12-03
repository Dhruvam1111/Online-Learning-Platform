package com.olp.service.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.net.URI;
import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LocalStorageServiceBatch38Test {
    @TempDir Path temp;
    private LocalStorageService storage() {
        return new LocalStorageService(temp.toString(), "http://localhost:8080/", "unit-test-key");
    }
    @Test void multipartRoundTripAndDelete() throws Exception {
        LocalStorageService storage = storage();
        byte[] data = {1, 2, 3};
        MockMultipartFile file = new MockMultipartFile("file", "demo.bin", "application/octet-stream", data);
        assertEquals("folder/demo.bin", storage.upload("folder/demo.bin", file));
        assertTrue(storage.exists("folder/demo.bin"));
        try (var stream = storage.loadAsResource("folder/demo.bin").getInputStream()) {
            assertArrayEquals(data, stream.readAllBytes());
        }
        storage.delete("folder/demo.bin");
        assertFalse(storage.exists("folder/demo.bin"));
        storage.delete("folder/demo.bin");
    }
    @Test void emptyMultipartRejected() {
        LocalStorageService storage = storage();
        assertThrows(IllegalArgumentException.class, () -> storage.upload("x", (MultipartFile) null));
        assertThrows(IllegalArgumentException.class, () -> storage.upload("x", new MockMultipartFile("file", new byte[0])));
    }
    @Test void multipartReadFailureWrapped() throws IOException {
        MultipartFile file = mock(MultipartFile.class);
        when(file.getInputStream()).thenThrow(new IOException("read failed"));
        assertThrows(IllegalStateException.class, () -> storage().upload("x", file));
    }
    @Test void parentIsFileCausesUploadFailure() throws Exception {
        Files.writeString(temp.resolve("parent"), "not a directory");
        assertThrows(IllegalStateException.class, () -> storage().upload("parent/child", new ByteArrayInputStream(new byte[]{1}), 1, "text/plain"));
    }
    @Test void initializationHandlesExistingFile() throws Exception {
        Path file = Files.writeString(temp.resolve("root-file"), "file");
        LocalStorageService storage = new LocalStorageService(file.toString());
        assertEquals("LOCAL", storage.getProviderName());
        assertFalse(storage.exists("child"));
    }
    @Test void rejectsInvalidAndMissingKeys() {
        LocalStorageService storage = storage();
        assertFalse(storage.exists(null));
        assertFalse(storage.exists(" "));
        assertFalse(storage.exists("../outside"));
        assertThrows(IllegalArgumentException.class, () -> storage.loadAsResource(null));
        assertThrows(IllegalArgumentException.class, () -> storage.loadAsResource(" "));
        assertThrows(IllegalArgumentException.class, () -> storage.loadAsResource("missing"));
        assertThrows(IllegalArgumentException.class, () -> storage.loadAsResource("../outside"));
        storage.delete(null);
        storage.delete(" ");
        assertEquals("", storage.getPublicUrl(null));
        assertEquals("", storage.getPublicUrl(" "));
        assertEquals("http://localhost:8080/api/storage/files/test.txt", storage.getPublicUrl("/test.txt"));
    }
    @Test void nonemptyDirectoryDeleteFailureLeavesDirectory() throws Exception {
        Files.createDirectories(temp.resolve("folder"));
        Files.writeString(temp.resolve("folder/child"), "data");
        LocalStorageService storage = storage();
        storage.delete("folder");
        assertTrue(storage.exists("folder/child"));
    }
    @Test void signedUrlsSupportDefaultExpirationAndRejectInvalidTokens() {
        LocalStorageService storage = storage();
        String key = "demo.txt";
        String url = storage.generatePresignedUploadUrl(key, "text/plain", null);
        Map<String,String> query = Arrays.stream(URI.create(url).getRawQuery().split("&"))
                .map(s -> s.split("=", 2)).collect(Collectors.toMap(s -> s[0], s -> s[1]));
        long expires = Long.parseLong(query.get("expires"));
        String sig = query.get("sig");
        assertTrue(expires > Instant.now().getEpochSecond());
        assertTrue(storage.validateToken("UPLOAD", key, expires, sig));
        assertFalse(storage.validateToken("download", key, expires, sig));
        assertFalse(storage.validateToken(null, key, expires, sig));
        assertFalse(storage.validatePresignedToken(null, "upload", expires, sig));
        assertFalse(storage.validatePresignedToken(key, null, expires, sig));
        assertFalse(storage.validatePresignedToken(key, "upload", expires, null));
        assertFalse(storage.validatePresignedToken(key, "upload", Instant.now().minusSeconds(60).getEpochSecond(), sig));
        assertTrue(storage.generatePresignedDownloadUrl(key, null).contains("/presigned/download?"));
    }
    @Test void nullPublicBaseUsesDefault() {
        LocalStorageService storage = new LocalStorageService(temp.toString(), null, "unit-test-key");
        assertEquals("http://localhost:8080/api/storage/files/demo", storage.getPublicUrl("demo"));
    }
}
