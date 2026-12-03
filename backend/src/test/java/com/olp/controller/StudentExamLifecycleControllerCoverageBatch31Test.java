package com.olp.controller;

import com.olp.dto.*;
import com.olp.dto.StudentExamDtos.*;
import com.olp.dto.PaymentSimulationDtos.*;
import com.olp.entity.User;
import com.olp.entity.Coupon;
import com.olp.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.mock.web.MockMultipartFile;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StudentExamLifecycleControllerCoverageBatch31Test {
    private final StudentExamLifecycleService service = mock(StudentExamLifecycleService.class);
    private final StudentExamLifecycleController controller = new StudentExamLifecycleController(service);
    private final User user = mock(User.class);
    private Authentication auth() {
        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(user);
        return auth;
    }
    private Authentication invalidAuth() {
        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn("anonymous");
        return auth;
    }

    @Test void missingOrWrongPrincipalIsUnauthorized() {
        assertEquals(401, assertThrows(ResponseStatusException.class, () -> controller.list(null, null)).getStatusCode().value());
        assertEquals(401, assertThrows(ResponseStatusException.class, () -> controller.list(null, invalidAuth())).getStatusCode().value());
        verifyNoInteractions(service);
    }
    @Test void eligibilityDelegates() {
        ExamEligibilityResponse result = mock(ExamEligibilityResponse.class);
        when(service.eligibility(user, 4)).thenReturn(result);
        assertSame(result, controller.eligibility(4, auth()));
        verify(service).eligibility(user, 4);
    }
    @Test void startsExam() {
        ExamStartResponse result = mock(ExamStartResponse.class);
        when(service.start(user, 4)).thenReturn(result);
        assertSame(result, controller.start(4, auth()));
    }
    @Test void savesAnswer() {
        var request = new StudentExamAnswerRequest(2, "answer");
        var result = new SavedAnswer(2, "answer", java.time.LocalDateTime.now());
        when(service.save(user, 5, request)).thenReturn(result);
        assertSame(result, controller.save(5, request, auth()));
    }
    @Test void submitsExam() {
        AttemptState result = new AttemptState(5, 4, "submitted", java.time.LocalDateTime.of(2026, 12, 1, 10, 0), java.time.LocalDateTime.of(2026, 12, 1, 11, 0), 0L, List.of());
        when(service.submit(user, 5)).thenReturn(result);
        assertSame(result, controller.submit(5, auth()));
    }
    @Test void returnsResult() {
        ExamResult result = new ExamResult(5, 4, "published", new BigDecimal("8"), BigDecimal.TEN, java.time.LocalDateTime.of(2026, 12, 1, 12, 0), true, List.of());
        when(service.result(user, 5)).thenReturn(result);
        assertSame(result, controller.result(5, auth()));
    }
    @Test void listsAndReadsAttempt() {
        var rows = List.of(new ExamListItem(4, 2, "Networks exam", "open", "Answer all questions", java.time.LocalDateTime.of(2026, 12, 1, 10, 0), java.time.LocalDateTime.of(2026, 12, 1, 11, 0), 60, BigDecimal.TEN, BigDecimal.ZERO, false, true));
        when(service.list(user, "open")).thenReturn(rows);
        assertSame(rows, controller.list("open", auth()));
        AttemptState result = new AttemptState(5, 4, "in_progress", java.time.LocalDateTime.of(2026, 12, 1, 10, 0), java.time.LocalDateTime.of(2026, 12, 1, 11, 0), 3600L, List.of());
        when(service.attempt(user, 5)).thenReturn(result);
        assertSame(result, controller.attempt(5, auth()));
    }

}
