package com.olp.service;

import com.olp.entity.VideoUpload;
import com.olp.service.storage.ObjectStorageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class VideoTranscodeServiceBatch260Test {
    private final ObjectStorageService storage = mock(ObjectStorageService.class);
    private final VideoTranscodeService service = new VideoTranscodeService(null, null, null, null, storage);

    @TempDir Path temp;

    @Test void missingSourceUsesManifestFallback() {
        VideoUpload upload = mock(VideoUpload.class);
        when(upload.getId()).thenReturn("batch260-fallback");
        when(upload.getStoragePath()).thenReturn(temp.resolve("missing.mp4").toString());
        ReflectionTestUtils.invokeMethod(service, "executeAdaptiveBitrateTranscoding", upload);
        verify(storage).upload(eq("media/hls/batch260-fallback/master.m3u8"), any(InputStream.class), anyLong(), eq("application/vnd.apple.mpegurl"));
        verify(storage).upload(eq("media/hls/batch260-fallback/stream_720p.m3u8"), any(InputStream.class), anyLong(), eq("application/vnd.apple.mpegurl"));
        verify(storage).upload(eq("media/dash/batch260-fallback/manifest.mpd"), any(InputStream.class), anyLong(), eq("application/dash+xml"));
    }

    @Test void absentStorageIsHandled() {
        VideoTranscodeService withoutStorage = new VideoTranscodeService(null, null, null, null);
        assertDoesNotThrow(() -> ReflectionTestUtils.invokeMethod(withoutStorage, "generateAndStoreHlsManifests", "batch260"));
        assertDoesNotThrow(() -> ReflectionTestUtils.invokeMethod(withoutStorage, "generateAndStoreDashManifest", "batch260"));
    }

    @Test void temporaryDirectoryCleanupHandlesExistingAndMissingPaths() throws Exception {
        Path directory = Files.createDirectory(temp.resolve("nested"));
        Files.writeString(directory.resolve("file.txt"), "test");
        ReflectionTestUtils.invokeMethod(service, "deleteTempDir", directory);
        assertFalse(Files.exists(directory));
        assertDoesNotThrow(() -> ReflectionTestUtils.invokeMethod(service, "deleteTempDir", directory));
    }
}
