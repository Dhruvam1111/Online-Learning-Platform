package com.olp.controller;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import com.olp.dto.*;
import com.olp.entity.User;
import com.olp.service.DescriptiveGradingService;
import com.olp.service.GradingResultVersioningService;
import org.springframework.security.core.Authentication;
import java.math.BigDecimal;
import java.util.List;
import static org.mockito.Mockito.*;

class InstructorGradingControllerBatch68Test {
    private final DescriptiveGradingService grading = mock(DescriptiveGradingService.class);
    private final GradingResultVersioningService versions = mock(GradingResultVersioningService.class);
    private final Authentication auth = mock(Authentication.class);
    private final User user = mock(User.class);

    @Test
    void sizeOnlyDefaultsPageToZero() {
        when(grading.resolveUser(auth)).thenReturn(user);
        PageResponse<DescriptiveSubmissionResponse> expected = new PageResponse<>(List.of(), 0, 5, 0, 0, true);
        when(grading.getGradingQueuePaged(user, 1, 2, "pending", 0, 5)).thenReturn(expected);
        var result = new InstructorGradingController(grading).getGradingQueue(auth, 1, 2, "pending", null, 5);
        assertEquals(200, result.getStatusCode().value());
        assertSame(expected, result.getBody());
        verify(grading).getGradingQueuePaged(user, 1, 2, "pending", 0, 5);
    }

    @Test
    void pageOnlyDefaultsSizeToTwenty() {
        when(grading.resolveUser(auth)).thenReturn(user);
        PageResponse<DescriptiveSubmissionResponse> expected = new PageResponse<>(List.of(), 2, 20, 0, 0, true);
        when(grading.getGradingQueuePaged(user, 1, 2, "pending", 2, 20)).thenReturn(expected);
        var result = new InstructorGradingController(grading, versions).getGradingQueue(auth, 1, 2, "pending", 2, null);
        assertEquals(200, result.getStatusCode().value());
        assertSame(expected, result.getBody());
        verify(grading).getGradingQueuePaged(user, 1, 2, "pending", 2, 20);
    }

    @Test
    void overrideAttemptDelegatesToVersioningService() {
        when(grading.resolveUser(auth)).thenReturn(user);
        GradeOverrideRequest request = new GradeOverrideRequest(BigDecimal.TEN, "Corrected grade");
        request.setAttemptId(9);
        GradeOverrideResponse expected = new GradeOverrideResponse();
        when(versions.overrideAttemptGrade(user, 9, request)).thenReturn(expected);
        var result = new InstructorGradingController(grading, versions).overrideGrade(auth, request);
        assertEquals(200, result.getStatusCode().value());
        assertSame(expected, result.getBody());
        verify(versions).overrideAttemptGrade(user, 9, request);
    }

    @Test
    void overrideWithoutAnswerOrAttemptIsRejected() {
        when(grading.resolveUser(auth)).thenReturn(user);
        GradeOverrideRequest request = new GradeOverrideRequest(BigDecimal.TEN, "Corrected grade");
        var controller = new InstructorGradingController(grading, versions);
        var ex = assertThrows(IllegalArgumentException.class, () -> controller.overrideGrade(auth, request));
        assertEquals("Either answerId or attemptId must be provided for grade override", ex.getMessage());
        verifyNoInteractions(versions);
    }
}
