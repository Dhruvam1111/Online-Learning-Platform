package com.olp.controller;

import com.olp.dto.*;
import com.olp.dto.StudentExamDtos.*;
import com.olp.dto.PaymentSimulationDtos.*;
import com.olp.entity.User;
import com.olp.entity.Coupon;
import com.olp.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.mock.web.MockMultipartFile;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ExceptionalRefundControllerCoverageBatch31Test {
    private final ExceptionalRefundService service = mock(ExceptionalRefundService.class);
    private final ExceptionalRefundController controller = new ExceptionalRefundController(service);
    private final User user = mock(User.class);

    @Test void submitsRequest() {
        var request = new RefundRequest("payment-1", new BigDecimal("20"), "reason");
        Map<String,Object> expected = Map.of("status", "pending");
        when(service.request(user, request)).thenReturn(expected);
        assertSame(expected, controller.request(user, request));
    }
    @Test void listsRequests() {
        List<Map<String,Object>> expected = List.of(Map.of("status", "pending"));
        when(service.list(user)).thenReturn(expected);
        assertSame(expected, controller.list(user));
    }
    @Test void returnsQueue() {
        var expected = new RefundQueueResponse(List.of(), 0, 0, null);
        when(service.queue(user, "pending", "", 0, 20)).thenReturn(expected);
        assertSame(expected, controller.queue(user, "pending", "", 0, 20));
    }
    @Test void rejectsMissingBody() {
        assertThrows(IllegalArgumentException.class, () -> controller.decide(user, "r1", null));
        verifyNoInteractions(service);
    }
    @Test void missingOrBlankAmountUsesNull() {
        Map<String,Object> expected = Map.of("status", "approved");
        when(service.decide(user, "r1", "approve", "reason", null)).thenReturn(expected);
        assertSame(expected, controller.decide(user, "r1", Map.of("decision", "approve", "reason", "reason")));
        assertSame(expected, controller.decide(user, "r1", Map.of("decision", "approve", "reason", "reason", "approvedAmount", "  ")));
        verify(service, times(2)).decide(user, "r1", "approve", "reason", null);
    }
    @Test void parsesApprovedAmount() {
        var amount = new BigDecimal("10.50");
        Map<String,Object> expected = Map.of("status", "approved");
        when(service.decide(user, "r1", "approve", "reason", amount)).thenReturn(expected);
        assertSame(expected, controller.decide(user, "r1", Map.of("decision", "approve", "reason", "reason", "approvedAmount", " 10.50 ")));
    }
    @Test void rejectsMalformedAmount() {
        assertEquals("Approved amount must be a valid decimal number.", assertThrows(IllegalArgumentException.class, () -> controller.decide(user, "r1", Map.of("approvedAmount", "bad"))).getMessage());
        verifyNoInteractions(service);
    }

}
