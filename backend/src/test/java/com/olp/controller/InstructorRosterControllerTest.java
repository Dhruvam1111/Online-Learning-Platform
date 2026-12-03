package com.olp.controller;

import com.olp.dto.*;
import com.olp.entity.User;
import com.olp.service.InstructorRosterService;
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

class InstructorRosterControllerTest {
    private final InstructorRosterService service = mock(InstructorRosterService.class);
    private final InstructorRosterController controller = new InstructorRosterController(service);
    private final Authentication auth = mock(Authentication.class);
    private final User user = mock(User.class);
    @BeforeEach
    void setUp() {
        when(service.resolveUser(auth)).thenReturn(user);
    }
    @Test
    void getsRoster() {
        CourseRosterResponse expected = mock(CourseRosterResponse.class);
        when(service.getCourseRoster(7, "alice", 1, 10, "name", "asc", user)).thenReturn(expected);
        ResponseEntity<CourseRosterResponse> result = controller.getCourseRoster(7, "alice", 1, 10, "name", "asc", auth);
        assertEquals(200, result.getStatusCode().value());
        assertSame(expected, result.getBody());
        verify(service).getCourseRoster(7, "alice", 1, 10, "name", "asc", user);
    }
    @Test
    void getsStudentsAlias() {
        CourseRosterResponse expected = mock(CourseRosterResponse.class);
        when(service.getCourseRoster(7, null, 0, 20, "enrolledAt", "desc", user)).thenReturn(expected);
        ResponseEntity<CourseRosterResponse> result = controller.getCourseStudents(7, null, 0, 20, "enrolledAt", "desc", auth);
        assertEquals(200, result.getStatusCode().value());
        assertSame(expected, result.getBody());
        verify(service).getCourseRoster(7, null, 0, 20, "enrolledAt", "desc", user);
    }
    @Test
    void getsSummary() {
        CourseRosterSummaryResponse expected = mock(CourseRosterSummaryResponse.class);
        when(service.getRosterSummary(7, user)).thenReturn(expected);
        ResponseEntity<CourseRosterSummaryResponse> result = controller.getCourseRosterSummary(7, auth);
        assertEquals(200, result.getStatusCode().value());
        assertSame(expected, result.getBody());
        verify(service).getRosterSummary(7, user);
    }

}
