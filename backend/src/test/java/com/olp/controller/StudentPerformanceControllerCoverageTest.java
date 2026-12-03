package com.olp.controller;

import com.olp.entity.User;
import com.olp.dto.StudentPerformanceDtos.*;
import com.olp.service.StudentPerformanceService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import java.util.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StudentPerformanceControllerCoverageTest {
    private final StudentPerformanceService service = mock(StudentPerformanceService.class);
    private final StudentPerformanceController controller = new StudentPerformanceController(service);
    private final Authentication auth = mock(Authentication.class);
    private final User student = mock(User.class);
    private final LocalDateTime time = LocalDateTime.of(2026, 1, 1, 12, 0);
    private final Topic topic = new Topic("Networks", 2, BigDecimal.ONE, BigDecimal.TEN, 10.0, true);

    @Test void overviewReturnsCurrentStudentSummary() {
        var overview = new Overview(1, 2, 80.0, 50.0, List.of());
        when(service.resolveStudent(auth)).thenReturn(student);
        when(service.overview(student)).thenReturn(overview);
        var response = controller.overview(auth);
        assertEquals(200, response.getStatusCode().value());
        assertSame(overview, response.getBody());
        verify(service).overview(student);
    }
    @Test void historyPassesCourseFilter() {
        var result = new Result(1, 2, "Networks", "EXAM", 3, "Midterm", BigDecimal.ONE, BigDecimal.TEN, 10.0, time);
        when(service.resolveStudent(auth)).thenReturn(student);
        when(service.history(student, 2)).thenReturn(List.of(result));
        var response = controller.history(2, auth);
        assertEquals(200, response.getStatusCode().value());
        assertEquals(List.of(result), response.getBody());
        verify(service).history(student, 2);
    }
    @Test void topicsReturnsAllCourseTopicsWhenFilterAbsent() {
        when(service.resolveStudent(auth)).thenReturn(student);
        when(service.topics(student, null)).thenReturn(List.of(topic));
        var response = controller.topics(null, auth);
        assertEquals(200, response.getStatusCode().value());
        assertEquals(List.of(topic), response.getBody());
        verify(service).topics(student, null);
    }
    @Test void practiceTopicsReturnsRequestedCourseTopics() {
        when(service.resolveStudent(auth)).thenReturn(student);
        when(service.practiceTopics(student, 2)).thenReturn(List.of(topic));
        var response = controller.practiceTopics(2, auth);
        assertEquals(200, response.getStatusCode().value());
        assertEquals(List.of(topic), response.getBody());
        verify(service).practiceTopics(student, 2);
    }
    @Test void trendReturnsRequestedCourseTrend() {
        var point = new TrendPoint(time, "EXAM", 3, 1, 80.0, 80.0);
        when(service.resolveStudent(auth)).thenReturn(student);
        when(service.trend(student, 2)).thenReturn(List.of(point));
        var response = controller.trend(2, auth);
        assertEquals(200, response.getStatusCode().value());
        assertEquals(List.of(point), response.getBody());
        verify(service).trend(student, 2);
    }
}
