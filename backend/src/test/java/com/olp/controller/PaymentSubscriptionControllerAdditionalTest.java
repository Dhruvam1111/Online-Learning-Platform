package com.olp.controller;

import com.olp.dto.*;
import com.olp.dto.PaymentSimulationDtos.*;
import com.olp.entity.*;
import com.olp.service.*;
import com.olp.repository.CourseRepository;
import com.olp.exception.InvalidCredentialsException;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentSubscriptionControllerAdditionalTest {
    private final PaymentSubscriptionService service = mock(PaymentSubscriptionService.class);
    private final User user = mock(User.class);
    private final PaymentSubscriptionController controller = new PaymentSubscriptionController(service);
    private final Map<String,Object> result = Map.of("id", "s1");
    @Test void listReturnsSubscriptions() {
        when(service.list(user)).thenReturn(List.of(result));
        assertEquals(List.of(result), controller.list(user));
    }
    @Test void createRejectsNull() {
        assertThrows(IllegalArgumentException.class, () -> controller.create(user, null));
        verifyNoInteractions(service);
    }
    @Test void createDelegatesAllFields() {
        var amount = BigDecimal.TEN;
        var request = new SubscriptionCreateRequest(1, "token", true, 2, "Plan", amount, amount);
        when(service.create(user, 1, "token", true, 2, "Plan", amount, amount)).thenReturn(result);
        assertSame(result, controller.create(user, request));
        verify(service).create(user, 1, "token", true, 2, "Plan", amount, amount);
    }
    @Test void cancelReturnsStatus() {
        assertEquals(Map.of("status", "cancelled"), controller.cancel(user, "s1"));
        verify(service).cancel(user, "s1");
    }
    @Test void quoteDelegates() {
        when(service.quote(user, "s1")).thenReturn(result);
        assertSame(result, controller.quote(user, "s1"));
    }
    @Test void approveRejectsNull() {
        assertThrows(IllegalArgumentException.class, () -> controller.approve(user, "s1", null));
        verifyNoInteractions(service);
    }
    @Test void approveDelegates() {
        var request = new SubscriptionApprovalRequest(true, BigDecimal.TEN, "r1");
        when(service.approve(user, "s1", true, BigDecimal.TEN, "r1")).thenReturn(result);
        assertSame(result, controller.approve(user, "s1", request));
        verify(service).approve(user, "s1", true, BigDecimal.TEN, "r1");
    }
}
