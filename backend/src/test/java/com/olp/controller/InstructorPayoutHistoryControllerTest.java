package com.olp.controller;

import com.olp.dto.*;
import com.olp.entity.User;
import com.olp.service.InstructorPayoutHistoryService;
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

class InstructorPayoutHistoryControllerTest {
    private final InstructorPayoutHistoryService service = mock(InstructorPayoutHistoryService.class);
    private final InstructorPayoutHistoryController controller = new InstructorPayoutHistoryController(service);
    private final Authentication auth = mock(Authentication.class);
    private final User user = mock(User.class);
    @BeforeEach
    void setUp() {
        when(service.resolveUser(auth)).thenReturn(user);
    }
    @Test
    void getsFilteredHistory() {
        PayoutHistoryResponse expected = mock(PayoutHistoryResponse.class);
        when(service.getPayoutHistory(user, 5, "successful", "2026-01-01", "2026-02-01", "ref", 1, 10)).thenReturn(expected);
        ResponseEntity<PayoutHistoryResponse> result = controller.getPayoutHistory(5, "successful", "2026-01-01", "2026-02-01", "ref", 1, 10, auth);
        assertEquals(200, result.getStatusCode().value());
        assertSame(expected, result.getBody());
        verify(service).getPayoutHistory(user, 5, "successful", "2026-01-01", "2026-02-01", "ref", 1, 10);
    }
    @Test
    void getsUnfilteredHistory() {
        PayoutHistoryResponse expected = mock(PayoutHistoryResponse.class);
        when(service.getPayoutHistory(user, null, "ALL", null, null, null, 0, 20)).thenReturn(expected);
        ResponseEntity<PayoutHistoryResponse> result = controller.getPayoutHistory(null, "ALL", null, null, null, 0, 20, auth);
        assertEquals(200, result.getStatusCode().value());
        assertSame(expected, result.getBody());
        verify(service).getPayoutHistory(user, null, "ALL", null, null, null, 0, 20);
    }
    @Test
    void getsSummary() {
        PayoutStatusSummaryDto expected = mock(PayoutStatusSummaryDto.class);
        when(service.getPayoutStatusSummary(user, 5)).thenReturn(expected);
        ResponseEntity<PayoutStatusSummaryDto> result = controller.getPayoutSummary(5, auth);
        assertEquals(200, result.getStatusCode().value());
        assertSame(expected, result.getBody());
        verify(service).getPayoutStatusSummary(user, 5);
    }
    @Test
    void getsDetail() {
        PayoutDetailResponse expected = mock(PayoutDetailResponse.class);
        when(service.getPayoutDetail(user, "ref-123")).thenReturn(expected);
        ResponseEntity<PayoutDetailResponse> result = controller.getPayoutDetail("ref-123", auth);
        assertEquals(200, result.getStatusCode().value());
        assertSame(expected, result.getBody());
        verify(service).getPayoutDetail(user, "ref-123");
    }

}
