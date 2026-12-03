package com.olp.controller;

import com.olp.dto.*;
import com.olp.entity.User;
import com.olp.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.ResponseEntity;
import java.util.*;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StudentExamMonitoringControllerCoverageTest {
    private final ExamActivityLogService service = mock(ExamActivityLogService.class);
    private final StudentExamMonitoringController controller = new StudentExamMonitoringController(service);
    private final User user = mock(User.class);
    private final Authentication auth = new UsernamePasswordAuthenticationToken(user, null);

    @Test
    void recordEventReturnsServiceResponse() {
        var request = mock(ExamMonitoringEventRequest.class);
        var item = mock(ExamMonitoringEventResponse.class);
        when(service.recordMonitoringEvent(user, 5, request)).thenReturn(item);
        var response = controller.recordEvent(5, request, auth);
        assertEquals(200, response.getStatusCode().value());
        assertSame(item, response.getBody());
    }

    @Test
    void recordConsentDelegatesAndReturnsSuccess() {
        var request = mock(ScreenShareConsentRequest.class);
        var response = controller.recordScreenShareConsent(5, request, auth);
        verify(service).recordScreenShareConsent(user, 5, request);
        assertEquals(200, response.getStatusCode().value());
        assertTrue(response.getBody().isSuccess());
        assertEquals("Screen sharing consent recorded successfully", response.getBody().getMessage());
    }

    @Test
    void logsReturnsServiceList() {
        List<ExamMonitoringLogDto> items = List.of(mock(ExamMonitoringLogDto.class));
        when(service.getAttemptLogs(user, 5)).thenReturn(items);
        var response = controller.getAttemptLogs(5, auth);
        assertEquals(200, response.getStatusCode().value());
        assertSame(items, response.getBody());
    }

    @Test
    void questionsReturnsServiceList() {
        List<ExamQuestionItemDto> items = List.of(mock(ExamQuestionItemDto.class));
        when(service.getStudentAttemptQuestions(user, 5)).thenReturn(items);
        var response = controller.getAttemptQuestions(5, auth);
        assertEquals(200, response.getStatusCode().value());
        assertSame(items, response.getBody());
    }

    @Test
    void missingAuthenticationIsRejected() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> controller.getAttemptLogs(5, null));
        assertEquals(401, ex.getStatusCode().value());
        verifyNoInteractions(service);
    }

    @Test
    void nonUserPrincipalIsRejected() {
        Authentication wrong = new UsernamePasswordAuthenticationToken("anonymousUser", null);
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> controller.getAttemptLogs(5, wrong));
        assertEquals(401, ex.getStatusCode().value());
        verifyNoInteractions(service);
    }
}
