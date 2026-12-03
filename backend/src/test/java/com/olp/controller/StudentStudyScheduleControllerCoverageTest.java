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

class StudentStudyScheduleControllerCoverageTest {
    private final StudyScheduleService service = mock(StudyScheduleService.class);
    private final StudentStudyScheduleController controller = new StudentStudyScheduleController(service);
    private final User user = mock(User.class);
    private final Authentication auth = new UsernamePasswordAuthenticationToken(user, null);

    @Test
    void scheduleReturnsServiceResult() {
        LocalDateTime start = LocalDateTime.of(2026, 1, 1, 9, 0);
        LocalDateTime end = start.plusDays(7);
        List<StudyScheduleResponse> items = List.of(mock(StudyScheduleResponse.class));
        when(service.getStudentSchedule(user, start, end)).thenReturn(items);
        var response = controller.getSchedule(start, end, auth);
        assertEquals(200, response.getStatusCode().value());
        assertSame(items, response.getBody());
    }

    @Test
    void customItemReturnsCreated() {
        var request = mock(StudyScheduleRequest.class);
        var item = mock(StudyScheduleResponse.class);
        when(service.createCustomItem(user, request)).thenReturn(item);
        var response = controller.createCustomItem(request, auth);
        assertEquals(201, response.getStatusCode().value());
        assertSame(item, response.getBody());
    }

    @Test
    void generateReturnsSchedule() {
        var request = mock(StudyScheduleGenerateRequest.class);
        List<StudyScheduleResponse> items = List.of(mock(StudyScheduleResponse.class));
        when(service.generatePersonalizedSchedule(user, request)).thenReturn(items);
        var response = controller.generateSchedule(request, auth);
        assertEquals(200, response.getStatusCode().value());
        assertSame(items, response.getBody());
    }

    @Test
    void markCompleteDelegatesFlag() {
        var item = mock(StudyScheduleResponse.class);
        when(service.markItemCompleted(user, 7, false)).thenReturn(item);
        var response = controller.markComplete(7, false, auth);
        assertEquals(200, response.getStatusCode().value());
        assertSame(item, response.getBody());
    }

    @Test
    void deleteReturnsSuccess() {
        var response = controller.deleteItem(7, auth);
        verify(service).deleteItem(user, 7);
        assertEquals(200, response.getStatusCode().value());
        assertTrue(response.getBody().isSuccess());
        assertEquals("Schedule item deleted successfully", response.getBody().getMessage());
    }

    @Test
    void missingAuthenticationIsRejected() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> controller.getSchedule(null, null, null));
        assertEquals(401, ex.getStatusCode().value());
        verifyNoInteractions(service);
    }

    @Test
    void nonUserPrincipalIsRejected() {
        Authentication wrong = new UsernamePasswordAuthenticationToken("anonymousUser", null);
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> controller.getSchedule(null, null, wrong));
        assertEquals(401, ex.getStatusCode().value());
        verifyNoInteractions(service);
    }
}
