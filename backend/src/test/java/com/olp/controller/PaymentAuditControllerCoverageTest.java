package com.olp.controller;

import com.olp.entity.User;
import com.olp.service.PaymentAuditService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import java.util.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentAuditControllerCoverageTest {
    private final PaymentAuditService service = mock(PaymentAuditService.class);
    private final PaymentAuditController controller = new PaymentAuditController(service);

    @Test void nullUserIsDenied() {
        assertThrows(AccessDeniedException.class, () -> controller.history(null));
        verifyNoInteractions(service);
    }
    @Test void nonAdminIsDenied() {
        User user = mock(User.class);
        when(user.getRole()).thenReturn("student");
        assertThrows(AccessDeniedException.class, () -> controller.history(user));
        verifyNoInteractions(service);
    }
    @Test void adminHistoryRemovesTokensLabelsAndSortsRows() {
        User admin = mock(User.class);
        when(admin.getRole()).thenReturn("ADMIN");
        Map<String,Object> later = new HashMap<>(Map.of("recordedAt", "2026-12-02", "providerAccountToken", "secret", "id", 2));
        Map<String,Object> earlier = new HashMap<>(Map.of("recordedAt", "2026-12-01", "providerAccountToken", "other", "id", 1));
        when(service.list("payout.hold")).thenReturn(List.of(later));
        when(service.list("bank.account")).thenReturn(List.of(earlier));
        var rows = controller.history(admin);
        assertEquals(2, rows.size());
        assertEquals(1, rows.get(0).get("id"));
        assertEquals(2, rows.get(1).get("id"));
        assertEquals("bank.account", rows.get(0).get("type"));
        assertEquals("payout.hold", rows.get(1).get("type"));
        assertTrue(rows.stream().noneMatch(row -> row.containsKey("providerAccountToken")));
        verify(service, times(18)).list(anyString());
    }
    @Test void adminWithNoRecordsGetsEmptyList() {
        User admin = mock(User.class);
        when(admin.getRole()).thenReturn("admin");
        assertTrue(controller.history(admin).isEmpty());
        verify(service, times(18)).list(anyString());
    }
}
