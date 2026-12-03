package com.olp.service;

import com.olp.entity.*;
import com.olp.repository.*;
import org.junit.jupiter.api.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class VideoTranscodeServiceBatch42Test {
    private final VideoUploadRepository uploads = mock(VideoUploadRepository.class);
    private final LessonRepository lessons = mock(LessonRepository.class);
    private final EmailService email = mock(EmailService.class);
    private final org.springframework.context.ApplicationEventPublisher events = mock(org.springframework.context.ApplicationEventPublisher.class);
    private final com.olp.service.storage.ObjectStorageService storage = mock(com.olp.service.storage.ObjectStorageService.class);
    private VideoUpload upload(Lesson lesson, User uploader) {
        VideoUpload v = new VideoUpload("batch41",lesson,uploader,"video.mp4","video/mp4",10000L,5000L,2);
        v.setStatus(VideoUploadStatus.COMPLETED); when(uploads.findById("batch41")).thenReturn(Optional.of(v)); when(uploads.save(any(VideoUpload.class))).thenAnswer(i -> i.getArgument(0)); return v;
    }
    @Test void fallbackWithoutStorageOrLessonCompletes() {
        User uploader = new User(); uploader.setEmail("test@example.com"); uploader.setName("Test");
        upload(null,uploader); var service = new VideoTranscodeService(uploads,lessons,email,events);
        var result = service.enqueueTranscode("batch41").join(); assertEquals(VideoUploadStatus.READY,result.getStatus()); verifyNoInteractions(lessons);
        verify(email).sendVideoProcessingStatusEmail(eq("test@example.com"),eq("Test"),eq("video.mp4"),isNull(),eq("READY"),isNull());
    }
    @Test void storageFailureMarksUploadFailed() {
        Lesson lesson = new Lesson(); lesson.setTitle("Test lesson"); User uploader = new User(); uploader.setEmail("test@example.com"); uploader.setName("Test"); upload(lesson,uploader);
        when(storage.upload(anyString(),any(java.io.InputStream.class),anyLong(),anyString())).thenThrow(new IllegalStateException("storage failed"));
        var service = new VideoTranscodeService(uploads,lessons,email,events,storage);
        var result = service.enqueueTranscode("batch41").join(); assertEquals(VideoUploadStatus.FAILED,result.getStatus()); assertTrue(result.getFailureReason().contains("storage failed")); verifyNoInteractions(lessons);
        verify(email).sendVideoProcessingStatusEmail(eq("test@example.com"),eq("Test"),eq("video.mp4"),eq("Test lesson"),eq("FAILED"),contains("storage failed"));
    }
    @Test void uploaderWithoutEmailDoesNotSendNotification() {
        User uploader = new User(); upload(null,uploader);
        var service = new VideoTranscodeService(uploads,lessons,email,events,storage);
        assertEquals(VideoUploadStatus.READY,service.enqueueTranscode("batch41").join().getStatus()); verifyNoInteractions(email);
    }

}
