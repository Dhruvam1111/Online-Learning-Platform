package com.olp.controller;

import com.olp.dto.*;
import com.olp.entity.User;
import com.olp.service.StudentStudyScheduleService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.ResponseEntity;
import java.util.List;
import java.util.Map;
import java.time.OffsetDateTime;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StudentStudySessionControllerTest {
    private final StudentStudyScheduleService service = mock(StudentStudyScheduleService.class);
    private final StudentStudySessionController controller = new StudentStudySessionController(service);
    private final Authentication auth = mock(Authentication.class);
    private final User user = mock(User.class);
    private final OffsetDateTime start = OffsetDateTime.parse("2026-12-01T10:00:00Z");
    private StudySessionResponse session(boolean completed) {
        return new StudySessionResponse(8, 2, "Networks", "Networks revision",
                "Practice questions", start, start.plusHours(1), completed);
    }
    @Test
    void listsSessions() {
        OffsetDateTime from = OffsetDateTime.parse("2026-12-01T10:00:00Z");
        OffsetDateTime to = from.plusDays(7);
        List<StudySessionResponse> expected = List.of(session(false));
        when(service.list(auth, from, to)).thenReturn(expected);
        assertSame(expected, controller.list(from, to, auth));
        verify(service).list(auth, from, to);
    }
    @Test
    void createsSession() {
        StudySessionRequest request = new StudySessionRequest(2, "Networks revision", "Practice questions", start, start.plusHours(1));
        StudySessionResponse expected = session(false);
        when(service.create(auth, request)).thenReturn(expected);
        ResponseEntity<StudySessionResponse> result = controller.create(request, auth);
        assertEquals(201, result.getStatusCode().value());
        assertSame(expected, result.getBody());
        verify(service).create(auth, request);
    }
    @Test
    void updatesSession() {
        StudySessionRequest request = new StudySessionRequest(2, "Networks revision", "Practice questions", start, start.plusHours(1));
        StudySessionResponse expected = session(false);
        when(service.update(auth, 8, request)).thenReturn(expected);
        assertSame(expected, controller.update(8, request, auth));
        verify(service).update(auth, 8, request);
    }
    @Test
    void marksComplete() {
        StudySessionResponse expected = session(true);
        when(service.markCompleted(auth, 8, true)).thenReturn(expected);
        assertSame(expected, controller.complete(8, true, auth));
        verify(service).markCompleted(auth, 8, true);
    }
    @Test
    void marksIncomplete() {
        StudySessionResponse expected = session(false);
        when(service.markCompleted(auth, 8, false)).thenReturn(expected);
        assertSame(expected, controller.complete(8, false, auth));
        verify(service).markCompleted(auth, 8, false);
    }
    @Test
    void deletesSession() {
        ResponseEntity<Void> response = controller.delete(8, auth);
        assertEquals(204, response.getStatusCode().value());
        assertNull(response.getBody());
        verify(service).delete(auth, 8);
    }
    @Test
    void getsSuggestions() {
        List<StudySuggestionResponse> expected = List.of(new StudySuggestionResponse(2, "Networks", "exam", 4, "Exam revision", start.plusDays(1), 60, "Upcoming exam"));
        when(service.suggestions(auth, 14)).thenReturn(expected);
        assertSame(expected, controller.suggestions(14, auth));
        verify(service).suggestions(auth, 14);
    }

}
