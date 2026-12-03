package com.olp.service.storage;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mock.web.MockMultipartFile;
import java.io.ByteArrayInputStream;
import java.time.Duration;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DelegatingObjectStorageServiceBatch36Test {
    private final LocalStorageService local = mock(LocalStorageService.class);
    private final S3ObjectStorageService s3 = mock(S3ObjectStorageService.class);
    private final StorageProperties properties = new StorageProperties();
    private final DelegatingObjectStorageService service = new DelegatingObjectStorageService(local,s3,properties);
    @Test void localDefault() { assertSame(local,service.getActiveService()); verifyNoInteractions(s3); }
    @Test void configuredS3Selected() { properties.setProvider("S3"); when(s3.isConfigured()).thenReturn(true); assertSame(s3,service.getActiveService()); }
    @Test void configuredR2Selected() { properties.setProvider("r2"); when(s3.isConfigured()).thenReturn(true); assertSame(s3,service.getActiveService()); }
    @Test void unconfiguredCloudFallsBack() { properties.setProvider("s3"); assertSame(local,service.getActiveService()); }
    @Test void unknownOrNullProviderFallsBack() { properties.setProvider("unknown"); assertSame(local,service.getActiveService()); properties.setProvider(null); assertSame(local,service.getActiveService()); }
    @Test void delegatesAllOperationsToActiveProvider() {
        properties.setProvider("s3"); when(s3.isConfigured()).thenReturn(true);
        var stream = new ByteArrayInputStream(new byte[]{1});
        var file = new MockMultipartFile("file","test.txt","text/plain",new byte[]{1});
        var duration = Duration.ofMinutes(5);
        var resource = new ByteArrayResource(new byte[]{1});
        when(s3.upload("k",stream,1L,"text/plain")).thenReturn("stream-result");
        when(s3.upload("k",file)).thenReturn("file-result");
        when(s3.generatePresignedUploadUrl("k","text/plain",duration)).thenReturn("upload-url");
        when(s3.generatePresignedDownloadUrl("k",duration)).thenReturn("download-url");
        when(s3.loadAsResource("k")).thenReturn(resource);
        when(s3.exists("k")).thenReturn(true);
        when(s3.getPublicUrl("k")).thenReturn("public-url");
        when(s3.getProviderName()).thenReturn("s3");
        assertEquals("stream-result",service.upload("k",stream,1L,"text/plain"));
        assertEquals("file-result",service.upload("k",file));
        assertEquals("upload-url",service.generatePresignedUploadUrl("k","text/plain",duration));
        assertEquals("download-url",service.generatePresignedDownloadUrl("k",duration));
        assertSame(resource,service.loadAsResource("k"));
        service.delete("k"); verify(s3).delete("k");
        assertTrue(service.exists("k"));
        assertEquals("public-url",service.getPublicUrl("k"));
        assertEquals("s3",service.getProviderName());
        verifyNoInteractions(local);
    }
}
