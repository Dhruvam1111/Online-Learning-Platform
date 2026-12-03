package com.olp.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import java.util.*;
import java.time.*;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class VideoUploadServiceBatch75Test {
    private final VideoUploadRepository uploads = mock(VideoUploadRepository.class);
    private final LessonRepository lessons = mock(LessonRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final VideoUploadService service = new VideoUploadService(uploads, lessons,
            mock(CourseRepository.class), mock(CourseInstructorRepository.class), users,
            mock(VideoStorageService.class), mock(VideoTranscodeService.class),
            mock(ContentDeclarationService.class), mock(EmailService.class),
            mock(org.springframework.context.ApplicationEventPublisher.class));

    @Test void missingPrincipalIsRejected() {
        Authentication auth = mock(Authentication.class);
        assertThrows(AccessDeniedException.class, () -> service.resolveUser(auth));
        verifyNoInteractions(users);
    }
    @Test void missingNamedUserIsRejected() {
        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn("missing@example.com");
        when(auth.getName()).thenReturn("missing@example.com");
        when(users.findByEmail("missing@example.com")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.resolveUser(auth));
    }
    @Test void uploadOperationsRejectMissingSession() {
        User user = new User("Instructor", "i@example.com", "hash", "instructor", "active");
        when(uploads.findById("missing")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.uploadChunk(user, "missing", 0, null));
        assertThrows(ResourceNotFoundException.class, () -> service.resumeUpload(user, "missing"));
        assertThrows(ResourceNotFoundException.class, () -> service.getUploadStatus(user, "missing"));
        assertThrows(ResourceNotFoundException.class, () -> service.retryUploadAfterFailure(user, "missing", null));
    }
    @Test void invalidLessonAndMissingHierarchyAreRejected() {
        User user = new User("Instructor", "i@example.com", "hash", "instructor", "active");
        InitiateVideoUploadRequest req = new InitiateVideoUploadRequest();
        req.setLessonId(4);
        Lesson lesson = mock(Lesson.class);
        when(lessons.findById(4)).thenReturn(Optional.of(lesson));
        when(lesson.getLessonType()).thenReturn(LessonType.MATERIAL);
        assertThrows(IllegalArgumentException.class, () -> service.initiateUpload(user, req));
        when(lesson.getLessonType()).thenReturn(LessonType.VIDEO);
        assertThrows(ResourceNotFoundException.class, () -> service.initiateUpload(user, req));
    }
    @Test void webhookRequiresCompletePayload() {
        service.setWebhookSecret("unit-test-secret");
        assertThrows(IllegalArgumentException.class, () -> service.processTranscoderWebhook("unit-test-secret", null));
        TranscoderWebhookRequest request = new TranscoderWebhookRequest();
        assertThrows(IllegalArgumentException.class, () -> service.processTranscoderWebhook("unit-test-secret", request));
        verifyNoInteractions(uploads);
    }
}
