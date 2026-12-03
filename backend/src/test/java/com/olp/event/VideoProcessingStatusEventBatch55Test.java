package com.olp.event;

import com.olp.entity.VideoUpload;
import com.olp.entity.VideoUploadStatus;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class VideoProcessingStatusEventBatch55Test {
    @Test void preservesFailurePayload() {
        Object source = new Object();
        VideoUpload upload = mock(VideoUpload.class);
        var event = new VideoProcessingStatusEvent(source, upload,
                VideoUploadStatus.TRANSCODING, VideoUploadStatus.FAILED, "Invalid format");
        assertSame(source, event.getSource());
        assertSame(upload, event.getVideoUpload());
        assertEquals(VideoUploadStatus.TRANSCODING, event.getOldStatus());
        assertEquals(VideoUploadStatus.FAILED, event.getNewStatus());
        assertEquals("Invalid format", event.getFailureReason());
    }
}
