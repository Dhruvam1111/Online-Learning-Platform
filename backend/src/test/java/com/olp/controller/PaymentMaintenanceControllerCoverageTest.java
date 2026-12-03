package com.olp.controller;

import com.olp.entity.User;
import com.olp.service.PaymentMaintenanceService;
import com.olp.service.PaymentSubscriptionService;
import com.olp.service.OrderExpirationService;
import com.olp.service.RoyaltyRefundService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import java.util.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentMaintenanceControllerCoverageTest {
    private final PaymentMaintenanceService maintenance = mock(PaymentMaintenanceService.class);
    private final PaymentSubscriptionService subscriptions = mock(PaymentSubscriptionService.class);
    private final OrderExpirationService expiry = mock(OrderExpirationService.class);
    private final RoyaltyRefundService royalties = mock(RoyaltyRefundService.class);
    private final PaymentMaintenanceController controller = new PaymentMaintenanceController(maintenance, subscriptions, expiry, royalties);

    @Test void missingUserIsDenied() {
        assertThrows(AccessDeniedException.class, () -> controller.run(null));
        verifyNoInteractions(maintenance, subscriptions, expiry, royalties);
    }
    @Test void studentIsDenied() {
        User student = mock(User.class);
        when(student.getRole()).thenReturn("student");
        assertThrows(AccessDeniedException.class, () -> controller.run(student));
        verifyNoInteractions(maintenance, subscriptions, expiry, royalties);
    }
    @Test void adminRunsAllMaintenanceOperations() {
        User admin = mock(User.class);
        when(admin.getRole()).thenReturn("admin");
        when(expiry.expireStaleOrders()).thenReturn(3);
        when(royalties.repairProcessedRefunds()).thenReturn(2);
        assertEquals(Map.of("expiredOrders", 3, "royaltyAdjustments", 2, "status", "completed", "mode", "simulation"), controller.run(admin));
        var sequence = inOrder(expiry, royalties, subscriptions, maintenance);
        sequence.verify(expiry).expireStaleOrders();
        sequence.verify(royalties).repairProcessedRefunds();
        sequence.verify(subscriptions).prepareNotices();
        sequence.verify(maintenance).reconcileDaily();
    }
}
