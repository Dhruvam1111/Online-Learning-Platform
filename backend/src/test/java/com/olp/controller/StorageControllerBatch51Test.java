package com.olp.controller;

import com.olp.dto.PresignedUrlRequest;
import com.olp.service.storage.*;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.server.ResponseStatusException;
import java.io.IOException;
import java.time.Duration;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StorageControllerBatch51Test {
    private final ObjectStorageService storage = mock(ObjectStorageService.class);
    private final LocalStorageService local = mock(LocalStorageService.class);
    private final StorageController controller = new StorageController(storage, local);

    @Test
    void nullExpirationDefaultsToOneHourForUploadAndDownload() {
        when(storage.generatePresignedUploadUrl("key", "text/plain", Duration.ofHours(1))).thenReturn("upload-url");
        when(storage.generatePresignedDownloadUrl("key", Duration.ofHours(1))).thenReturn("download-url");
        when(storage.getProviderName()).thenReturn("local");
        var upload = controller.generatePresignedUploadUrl(new PresignedUrlRequest("key", "text/plain", null));
        var download = controller.generatePresignedDownloadUrl("key", null);
        assertEquals(3600L, upload.getBody().getExpirationSeconds());
        assertEquals(3600L, download.getBody().getExpirationSeconds());
        verify(storage).generatePresignedUploadUrl("key", "text/plain", Duration.ofHours(1));
        verify(storage).generatePresignedDownloadUrl("key", Duration.ofHours(1));
    }

    @Test
    void blankUploadTokenUsesSignatureAndEmptyContent() {
        when(local.validateToken("UPLOAD", "key", 100L, "signature")).thenReturn(true);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setContent(new byte[0]);
        request.setContentType("text/plain");
        assertEquals(HttpStatus.OK, controller.handleLocalPresignedUpload("key", 100L, " ", "signature", request).getStatusCode());
        verify(storage).upload(eq("key"), any(), eq(0L), eq("text/plain"));
    }

    @Test
    void absentUploadTokenUsesSignatureAndReadFailureReturns500() throws Exception {
        when(local.validateToken("UPLOAD", "key", 100L, "signature")).thenReturn(true);
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getInputStream()).thenThrow(new IOException("read failure"));
        var error = assertThrows(ResponseStatusException.class, () -> controller.handleLocalPresignedUpload("key", 100L, null, "signature", request));
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, error.getStatusCode());
        verifyNoInteractions(storage);
    }

    @Test
    void blankDownloadTokenUsesSignature() {
        when(local.validateToken("DOWNLOAD", "key", 100L, "signature")).thenReturn(true);
        var resource = new ByteArrayResource(new byte[]{1});
        when(storage.loadAsResource("key")).thenReturn(resource);
        assertSame(resource, controller.handleLocalPresignedDownload("key", 100L, " ", "signature").getBody());
    }

    @Test
    void missingDownloadTokenAndInvalidSignatureAreRejected() {
        var error = assertThrows(ResponseStatusException.class, () -> controller.handleLocalPresignedDownload("key", 100L, null, "bad"));
        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        verify(local).validateToken("DOWNLOAD", "key", 100L, "bad");
        verifyNoInteractions(storage);
    }

    @Test
    void absentPublicFileReturns404() {
        var error = assertThrows(ResponseStatusException.class, () -> controller.getPublicFile("missing"));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(storage, never()).loadAsResource(anyString());
    }

    @ParameterizedTest
    @CsvSource({"a.PNG,image/png", "a.jpg,image/jpeg", "a.jpeg,image/jpeg", "a.webp,image/webp", "a.pdf,application/pdf", "a.mp4,video/mp4", "a.m3u8,application/vnd.apple.mpegurl", "a.ts,video/MP2T", "a.mpd,application/dash+xml", "a.bin,application/octet-stream"})
    void publicFileReturnsCorrectMediaType(String key, String expected) {
        var resource = new ByteArrayResource(new byte[]{1}) {
            @Override public String getFilename() { return key; }
        };
        when(storage.exists(key)).thenReturn(true);
        when(storage.loadAsResource(key)).thenReturn(resource);
        var response = controller.getPublicFile(key);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(resource, response.getBody());
        assertEquals(expected.toLowerCase(java.util.Locale.ROOT), response.getHeaders().getContentType().toString().toLowerCase(java.util.Locale.ROOT));
        assertEquals("inline; filename=\"" + key + "\"", response.getHeaders().getFirst("Content-Disposition"));
    }
}
