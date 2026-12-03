package com.olp.controller;

import com.olp.entity.User;
import com.olp.entity.AssessmentType;
import com.olp.dto.StudentQuestionReportView;
import com.olp.dto.StudentQuestionReportCreateRequest;
import com.olp.service.StudentQuestionReportingService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import java.util.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StudentQuestionReportingControllerCoverageTest {
    private final StudentQuestionReportingService service = mock(StudentQuestionReportingService.class);
    private final StudentQuestionReportingController controller = new StudentQuestionReportingController(service);
    private final Authentication auth = mock(Authentication.class);
    private final User student = mock(User.class);
    private final StudentQuestionReportView view = new StudentQuestionReportView(1, 2, AssessmentType.EXAM, 3, 4, 5, "AMBIGUOUS", "Unclear question", LocalDateTime.of(2026, 1, 1, 12, 0), null, null, null, null, false, null);

    @Test void reasonsReturnsSupportedValues() {
        assertEquals(List.of("AMBIGUOUS", "INCORRECT", "INCOMPLETE", "OTHER"), controller.reasons());
        verifyNoInteractions(service);
    }
    @Test void submitReturnsCreatedReport() {
        var request = new StudentQuestionReportCreateRequest(AssessmentType.EXAM, 3, 4, "AMBIGUOUS", "Unclear question", 5);
        when(service.currentStudent(auth)).thenReturn(student);
        when(service.submit(student, request)).thenReturn(view);
        var response = controller.submit(request, auth);
        assertEquals(201, response.getStatusCode().value());
        assertSame(view, response.getBody());
        verify(service).submit(student, request);
    }
    @Test void historyReturnsCurrentStudentReports() {
        when(service.currentStudent(auth)).thenReturn(student);
        when(service.history(student)).thenReturn(List.of(view));
        assertEquals(List.of(view), controller.history(auth));
        verify(service).history(student);
    }
    @Test void statusReturnsRequestedReport() {
        when(service.currentStudent(auth)).thenReturn(student);
        when(service.status(student, 1)).thenReturn(view);
        assertSame(view, controller.status(1, auth));
        verify(service).status(student, 1);
    }
    @Test void notificationsReturnsResolutionFeed() {
        when(service.currentStudent(auth)).thenReturn(student);
        when(service.resolutionFeed(student)).thenReturn(List.of(view));
        assertEquals(List.of(view), controller.resolved(auth));
        verify(service).resolutionFeed(student);
    }
}
