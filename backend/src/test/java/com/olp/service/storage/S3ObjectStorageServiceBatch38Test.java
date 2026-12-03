package com.olp.service.storage;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.time.Duration;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class S3ObjectStorageServiceBatch38Test {
    private final LocalStorageService local = mock(LocalStorageService.class);
    private S3ObjectStorageService cloud(String endpoint, boolean pathStyle, String publicUrl) {
        return new S3ObjectStorageService("bucket", "us-east-1", endpoint, "fake-access", "fake-secret", publicUrl, pathStyle, local);
    }
    private S3ObjectStorageService unconfigured() {
        return new S3ObjectStorageService("bucket", null, null, null, null, null, true, local);
    }
    @Test void unconfiguredDelegatesStreamAndFileOperations() throws Exception {
        S3ObjectStorageService service = unconfigured();
        assertFalse(service.isConfigured());
        assertEquals("LOCAL", service.getProviderName());
        InputStream stream = new ByteArrayInputStream(new byte[]{1});
        when(local.upload("key", stream, 1L, "text/plain")).thenReturn("key");
        assertEquals("key", service.upload("key", stream, 1, "text/plain"));
        var resource = new ByteArrayResource(new byte[]{1});
        when(local.loadAsResource("key")).thenReturn(resource);
        when(local.exists("key")).thenReturn(true);
        when(local.getPublicUrl("key")).thenReturn("local-url");
        assertSame(resource, service.loadAsResource("key"));
        assertTrue(service.exists("key"));
        assertEquals("local-url", service.getPublicUrl("key"));
        service.delete("key");
        verify(local).delete("key");
    }
    @Test void unconfiguredDelegatesPresignedUrls() {
        S3ObjectStorageService service = unconfigured();
        Duration expiration = Duration.ofMinutes(5);
        when(local.generatePresignedUploadUrl("key", "text/plain", expiration)).thenReturn("upload-url");
        when(local.generatePresignedDownloadUrl("key", expiration)).thenReturn("download-url");
        assertEquals("upload-url", service.generatePresignedUploadUrl("key", "text/plain", expiration));
        assertEquals("download-url", service.generatePresignedDownloadUrl("key", expiration));
    }
    @Test void configuredLocalCopyIsPreferredForRead() {
        S3ObjectStorageService service = cloud("https://storage.example.test", true, null);
        var resource = new ByteArrayResource(new byte[]{9});
        when(local.exists("key")).thenReturn(true);
        when(local.loadAsResource("key")).thenReturn(resource);
        assertSame(resource, service.loadAsResource("key"));
        verify(local).loadAsResource("key");
    }
    @Test void multipartDelegatesAndRejectsEmptyOrUnreadableFiles() throws Exception {
        S3ObjectStorageService service = unconfigured();
        when(local.upload(eq("key"), any(InputStream.class), eq(1L), eq("text/plain"))).thenReturn("key");
        assertEquals("key", service.upload("key", new MockMultipartFile("file", "a.txt", "text/plain", new byte[]{1})));
        assertThrows(IllegalArgumentException.class, () -> service.upload("key", (MultipartFile) null));
        assertThrows(IllegalArgumentException.class, () -> service.upload("key", new MockMultipartFile("file", new byte[0])));
        MultipartFile bad = mock(MultipartFile.class);
        when(bad.getInputStream()).thenThrow(new IOException("read failed"));
        assertThrows(IllegalStateException.class, () -> service.upload("key", bad));
    }
    @Test void pathStyleAndVirtualHostUrlsAreBuiltCorrectly() {
        assertEquals("https://storage.example.test/bucket/folder/item", cloud("https://storage.example.test/", true, null).getPublicUrl("/folder\\item"));
        assertEquals("https://bucket.storage.example.test/item", cloud("https://storage.example.test", false, null).getPublicUrl("item"));
        assertEquals("https://bucket.s3.us-east-1.amazonaws.com/item", cloud("", true, null).getPublicUrl("item"));
        assertEquals("https://cdn.example.test/item", cloud("", true, "https://cdn.example.test/").getPublicUrl("item"));
        assertEquals("https://cdn.example.test/", cloud("", true, "https://cdn.example.test/").getPublicUrl(null));
    }
    @Test void providersAndMissingCredentials() {
        assertTrue(cloud("", true, null).isConfigured());
        assertEquals("S3", cloud("", true, null).getProviderName());
        assertEquals("R2", cloud("https://example.r2.cloudflarestorage.com", true, null).getProviderName());
        assertEquals("R2", cloud("https://example.r2.dev", true, null).getProviderName());
        assertFalse(new S3ObjectStorageService("bucket", "us-east-1", "", "access", "", "", true, local).isConfigured());
        assertFalse(new S3ObjectStorageService("", "us-east-1", "", "access", "secret", "", true, local).isConfigured());
    }
    @Test void presignedUrlsUseDefaultAndCappedExpiration() {
        S3ObjectStorageService service = cloud("https://storage.example.test:9443", true, null);
        String upload = service.generatePresignedUploadUrl("item", "text/plain", null);
        String download = service.generatePresignedDownloadUrl("item", Duration.ofDays(9));
        assertEquals("/bucket/item", URI.create(upload).getPath());
        assertTrue(upload.contains("X-Amz-Expires=900"));
        assertTrue(download.contains("X-Amz-Expires=604800"));
        assertTrue(upload.matches(".*X-Amz-Signature=[a-f0-9]{64}$"));
        assertTrue(download.matches(".*X-Amz-Signature=[a-f0-9]{64}$"));
        assertTrue(cloud("", true, null).generatePresignedDownloadUrl("item", null).contains("X-Amz-Expires=900"));
        assertTrue(cloud("", true, null).generatePresignedUploadUrl("item", "text/plain", Duration.ofSeconds(60)).contains("X-Amz-Expires=60"));
    }
}
