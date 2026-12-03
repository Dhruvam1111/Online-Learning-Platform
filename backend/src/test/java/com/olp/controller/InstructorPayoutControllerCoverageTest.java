package com.olp.controller;

import com.olp.dto.*;
import com.olp.entity.User;
import com.olp.service.InstructorPayoutService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class InstructorPayoutControllerCoverageTest {
    private final InstructorPayoutService service = mock(InstructorPayoutService.class);
    private final InstructorPayoutController controller = new InstructorPayoutController(service);
    private final User user = mock(User.class);
    private final Authentication auth = mock(Authentication.class);
    @Test void earnings() {
        InstructorEarningsResponse expected = mock(InstructorEarningsResponse.class);
        when(service.getEarningsReport(user)).thenReturn(expected);
        var response = controller.getMyEarnings(user);
        assertEquals(200, response.getStatusCode().value());
        assertSame(expected, response.getBody());
        verify(service).getEarningsReport(user);
    }
    @Test void settle() {
        var response = controller.settlePayout(user, 9);
        assertEquals(200, response.getStatusCode().value());
        assertEquals("9", response.getBody().get("earningId"));
        verify(service).settleEarningPayout(user, 9);
    }
    @Test void haltWithReason() {
        var response = controller.haltPayout(user, 9, Map.of("reason", "dispute"));
        assertEquals(200, response.getStatusCode().value());
        assertEquals("halted", response.getBody().get("status"));
        verify(service).haltEarningPayout(user, 9, "dispute");
    }
    @Test void haltWithoutReason() {
        var response = controller.haltPayout(user, 9, Map.of());
        assertEquals(200, response.getStatusCode().value());
        assertEquals("halted", response.getBody().get("status"));
        verify(service).haltEarningPayout(user, 9, "Policy review hold");
    }
    @Test void haltWithoutBody() {
        var response = controller.haltPayout(user, 9, null);
        assertEquals(200, response.getStatusCode().value());
        assertEquals("halted", response.getBody().get("status"));
        verify(service).haltEarningPayout(user, 9, "Policy review hold");
    }
    @Test void unhalt() {
        var response = controller.unhaltPayout(user, 9, Map.of("reason", "resolved"));
        assertEquals(200, response.getStatusCode().value());
        assertEquals("unpaid", response.getBody().get("status"));
        verify(service).unhaltEarningPayout(user, 9, "resolved");
    }
    @Test void allEarnings() {
        List<InstructorEarningsResponse.SaleRecord> expected = List.of();
        when(service.getAllEarningsForAdmin(user)).thenReturn(expected);
        var response = controller.getAllEarningsForAdmin(user);
        assertEquals(200, response.getStatusCode().value());
        assertEquals(expected, response.getBody());
        verify(service).getAllEarningsForAdmin(user);
    }
    @Test void withdrawAll() {
        var request = new BankPayoutRequest("123456789012", "HDFC0001234", "Test Bank");
        Map<String,Object> expected = Map.of("status", "ok");
        when(service.withdrawAllEarningsForInstructor(user, request)).thenReturn(expected);
        var response = controller.withdrawAllEarnings(user, request);
        assertEquals(200, response.getStatusCode().value());
        assertEquals(expected, response.getBody());
        verify(service).withdrawAllEarningsForInstructor(user, request);
    }
    @Test void saved() {
        Map<String,Object> expected = Map.of("status", "ok");
        when(service.withdrawSavedAccount(user)).thenReturn(expected);
        assertEquals(expected, controller.withdrawSaved(user));
        verify(service).withdrawSavedAccount(user);
    }
    @Test void quote() {
        Map<String,Object> expected = Map.of("amount", 100);
        when(service.payoutQuote(user)).thenReturn(expected);
        assertEquals(expected, controller.quote(user));
        verify(service).payoutQuote(user);
    }
    @Test void history() {
        List<Map<String,Object>> expected = List.of(Map.of("id", 9));
        when(service.payoutHistory(user)).thenReturn(expected);
        assertEquals(expected, controller.history(user));
        verify(service).payoutHistory(user);
    }
    @Test void page() {
        Map<String,Object> expected = Map.of("page", 1);
        when(service.earningsPage(user, 1, 10)).thenReturn(expected);
        assertEquals(expected, controller.page(user, 1, 10));
        verify(service).earningsPage(user, 1, 10);
    }

}
