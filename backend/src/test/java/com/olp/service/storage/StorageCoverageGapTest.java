package com.olp.service.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.ByteArrayInputStream;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class StorageCoverageGapTest {

    @TempDir
    Path tempDir;

    @Test
    void localStorageNullPropertiesAndUnreadableFile() throws Exception {
        LocalStorageService nullProps = new LocalStorageService((StorageProperties) null);
        assertNotNull(nullProps);

        StorageProperties emptyProps = new StorageProperties();
        emptyProps.setUploadDir(null);
        emptyProps.setPublicBaseUrl(null);
        LocalStorageService nullFields = new LocalStorageService(emptyProps);
        assertNotNull(nullFields);

        LocalStorageService local = new LocalStorageService(tempDir.toString());
        local.upload("secret.txt", new ByteArrayInputStream("hi".getBytes()), 2, "text/plain");
        Path file = tempDir.resolve("secret.txt");
        try {
            Files.setPosixFilePermissions(file, Set.of());
            if (!Files.isReadable(file)) {
                assertThrows(IllegalArgumentException.class, () -> local.loadAsResource("secret.txt"));
            }
        } finally {
            Files.setPosixFilePermissions(file, Set.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE));
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void s3Ports80And443AndStatusBelow200() throws Exception {
        LocalStorageService local = new LocalStorageService(tempDir.toString());
        HttpClient http = mock(HttpClient.class);
        HttpResponse<Object> resp199 = mock(HttpResponse.class);
        when(resp199.statusCode()).thenReturn(199);
        when(resp199.body()).thenReturn("info");
        when(http.send(any(HttpRequest.class), any())).thenReturn(resp199);

        S3ObjectStorageService port80 = new S3ObjectStorageService(
                "olp-bucket", "us-east-1", "http://s3.example.com:80", "ak", "sk", "", true, local);
        ReflectionTestUtils.setField(port80, "httpClient", http);

        assertEquals("k1.txt", port80.upload("k1.txt", new ByteArrayInputStream("a".getBytes()), 1, "text/plain"));
        local.delete("k1.txt");
        assertThrows(IllegalArgumentException.class, () -> port80.loadAsResource("k1.txt"));
        port80.delete("k1.txt");
        assertFalse(port80.exists("k1.txt"));

        S3ObjectStorageService port443 = new S3ObjectStorageService(
                "olp-bucket", "us-east-1", "https://s3.example.com:443", "ak", "sk", "", true, local);
        ReflectionTestUtils.setField(port443, "httpClient", http);

        assertEquals("k2.txt", port443.upload("k2.txt", new ByteArrayInputStream("b".getBytes()), 1, "text/plain"));
        local.delete("k2.txt");
        assertThrows(IllegalArgumentException.class, () -> port443.loadAsResource("k2.txt"));
        port443.delete("k2.txt");
        assertFalse(port443.exists("k2.txt"));
    }
}
