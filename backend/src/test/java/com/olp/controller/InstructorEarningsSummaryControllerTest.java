package com.olp.controller;

import com.olp.dto.*;
import com.olp.entity.User;
import com.olp.service.InstructorEarningsSummaryService;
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

class InstructorEarningsSummaryControllerTest {
    private final InstructorEarningsSummaryService service = mock(InstructorEarningsSummaryService.class);
    private final InstructorEarningsSummaryController controller = new InstructorEarningsSummaryController(service);
    private final Authentication auth = mock(Authentication.class);
    private final User user = mock(User.class);
    @BeforeEach
    void setUp() {
        when(service.resolveUser(auth)).thenReturn(user);
    }
    @Test
    void getsSummary() {
        EarningsSummaryResponse expected = mock(EarningsSummaryResponse.class);
        when(service.getEarningsSummary(user, null, "ALL", null, null, "MONTH")).thenReturn(expected);
        ResponseEntity<EarningsSummaryResponse> result = controller.getEarningsSummary(null, "ALL", null, null, "MONTH", auth);
        assertEquals(200, result.getStatusCode().value());
        assertSame(expected, result.getBody());
        verify(service).getEarningsSummary(user, null, "ALL", null, null, "MONTH");
    }
    @Test
    void getsCourseSummary() {
        EarningsSummaryResponse expected = mock(EarningsSummaryResponse.class);
        when(service.getEarningsSummary(user, 7, "ALL", "2026-01-01", "2026-02-01", "DAY")).thenReturn(expected);
        ResponseEntity<EarningsSummaryResponse> result = controller.getCourseEarningsSummary(7, "ALL", "2026-01-01", "2026-02-01", "DAY", auth);
        assertEquals(200, result.getStatusCode().value());
        assertSame(expected, result.getBody());
        verify(service).getEarningsSummary(user, 7, "ALL", "2026-01-01", "2026-02-01", "DAY");
    }
    @Test
    void getsTransactions() {
        Map<String, Object> expected = Map.of("total", 1);
        when(service.getEarningsTransactions(user, 7, "ALL", null, null, 1, 25)).thenReturn(expected);
        ResponseEntity<Map<String, Object>> result = controller.getEarningsTransactions(7, "ALL", null, null, 1, 25, auth);
        assertEquals(200, result.getStatusCode().value());
        assertSame(expected, result.getBody());
        verify(service).getEarningsTransactions(user, 7, "ALL", null, null, 1, 25);
    }

}
