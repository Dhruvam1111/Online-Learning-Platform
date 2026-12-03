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

class GradingResultVersioningServiceBatch76Test {
    private final QuizAttemptAnswerRepository answers = mock(QuizAttemptAnswerRepository.class);
    private final QuizAttemptRepository attempts = mock(QuizAttemptRepository.class);
    private final GradingResultVersioningService service = new GradingResultVersioningService(
            mock(GradingResultVersionRepository.class), answers, attempts,
            mock(CourseRepository.class), mock(CourseInstructorRepository.class), mock(UserRepository.class));
    @Test void nullAndTransientAttemptsAreNotSaved() {
        service.recalculateAttemptScore(null);
        service.recalculateAttemptScore(new QuizAttempt());
        verifyNoInteractions(answers, attempts);
    }
    @Test void pendingAnswersAndNullMarksAreHandled() {
        QuizAttempt attempt = new QuizAttempt(); attempt.setId(5); attempt.setIsPublished(false);
        QuizAttemptAnswer pending = new QuizAttemptAnswer(); pending.setEvaluationStatus(EvaluationStatus.EVALUATED_UNPUBLISHED);
        QuizAttemptAnswer partial = new QuizAttemptAnswer(); partial.setEvaluationStatus(EvaluationStatus.PARTIALLY_CORRECT); partial.setAwardedMarks(new BigDecimal("2.50"));
        QuizAttemptAnswer published = mock(QuizAttemptAnswer.class);
        when(published.getEvaluationStatus()).thenReturn(EvaluationStatus.PUBLISHED);
        when(published.getAwardedMarks()).thenReturn(null);
        when(answers.findByAttemptId(5)).thenReturn(List.of(pending, partial, published));
        service.recalculateAttemptScore(attempt);
        assertEquals(new BigDecimal("2.50"), attempt.getObtainedMarks());
        assertFalse(attempt.getIsPublished());
        verify(attempts).save(attempt);
    }
    @Test void nullAnswerListProducesZero() {
        QuizAttempt attempt = new QuizAttempt(); attempt.setId(8);
        when(answers.findByAttemptId(8)).thenReturn(null);
        service.recalculateAttemptScore(attempt);
        assertEquals(BigDecimal.ZERO, attempt.getObtainedMarks());
        verify(attempts).save(attempt);
    }
    @Test void overrideRejectsMissingArguments() {
        User admin = new User("Admin", "a@example.com", "hash", "admin", "active"); admin.setId(1);
        assertThrows(IllegalArgumentException.class, () -> service.overrideAnswerGrade(admin, null, new GradeOverrideRequest()));
        assertThrows(IllegalArgumentException.class, () -> service.overrideAnswerGrade(admin, 1, null));
        assertThrows(IllegalArgumentException.class, () -> service.overrideAttemptGrade(admin, null, new GradeOverrideRequest()));
        assertThrows(IllegalArgumentException.class, () -> service.overrideAttemptGrade(admin, 1, null));
        verifyNoInteractions(answers, attempts);
    }
}
