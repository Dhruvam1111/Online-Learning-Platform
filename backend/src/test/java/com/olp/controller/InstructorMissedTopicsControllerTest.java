package com.olp.controller;

import com.olp.dto.*;
import com.olp.entity.User;
import com.olp.service.InstructorMissedTopicsService;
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

class InstructorMissedTopicsControllerTest {
    private final InstructorMissedTopicsService service = mock(InstructorMissedTopicsService.class);
    private final InstructorMissedTopicsController controller = new InstructorMissedTopicsController(service);
    private final Authentication auth = mock(Authentication.class);
    private final User user = mock(User.class);
    @BeforeEach
    void setUp() {
        when(service.resolveUser(auth)).thenReturn(user);
    }
    @Test
    void getsAnalytics() {
        MissedTopicsAnalyticsResponse expected = mock(MissedTopicsAnalyticsResponse.class);
        when(service.getMissedTopicsAnalytics(user, 7, 5, "ALL", null, null, null, false, 0.75, 3)).thenReturn(expected);
        ResponseEntity<MissedTopicsAnalyticsResponse> result = controller.getMissedTopicsAnalytics(7, 5, "ALL", null, null, null, false, 0.75, 3, auth);
        assertEquals(200, result.getStatusCode().value());
        assertSame(expected, result.getBody());
        verify(service).getMissedTopicsAnalytics(user, 7, 5, "ALL", null, null, null, false, 0.75, 3);
    }
    @Test
    void getsMissedQuestions() {
        List<MissedQuestionMetricDto> expected = List.of(mock(MissedQuestionMetricDto.class));
        when(service.getMissedQuestions(user, 7, 5, "QUIZ", 9, null, null, true, true, 0.8, 4)).thenReturn(expected);
        ResponseEntity<List<MissedQuestionMetricDto>> result = controller.getMissedQuestions(7, 5, "QUIZ", 9, null, null, true, true, 0.8, 4, auth);
        assertEquals(200, result.getStatusCode().value());
        assertSame(expected, result.getBody());
        verify(service).getMissedQuestions(user, 7, 5, "QUIZ", 9, null, null, true, true, 0.8, 4);
    }
    @Test
    void getsAiFeed() {
        MissedTopicsAiFeedDto expected = mock(MissedTopicsAiFeedDto.class);
        when(service.getMissedTopicsAiFeed(user, 7, 5, "ALL", null, "2026-01-01", "2026-02-01", false)).thenReturn(expected);
        ResponseEntity<MissedTopicsAiFeedDto> result = controller.getMissedTopicsAiFeed(7, 5, "ALL", null, "2026-01-01", "2026-02-01", false, auth);
        assertEquals(200, result.getStatusCode().value());
        assertSame(expected, result.getBody());
        verify(service).getMissedTopicsAiFeed(user, 7, 5, "ALL", null, "2026-01-01", "2026-02-01", false);
    }

}
