package com.olp.service;

import com.olp.entity.*;
import com.olp.repository.*;
import org.junit.jupiter.api.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class PaymentPolicyServiceBatch41Test {
    private final PaymentAuditService audit = mock(PaymentAuditService.class);
    private final WalletRepository locks = mock(WalletRepository.class);
    private final PaymentPolicyService service = new PaymentPolicyService(audit, locks);
    private User admin() { User u = new User(); u.setId(1); u.setRole("admin"); return u; }
    @Test void defaultCommissionTaxWithoutGovernance() {
        assertEquals(new BigDecimal("0.18"), service.current().get("commissionTaxRate"));
    }
    @Test void rejectsNullAndNegativeRatesAndNullPrice() {
        assertThrows(IllegalArgumentException.class, () -> service.update(admin(), null, BigDecimal.ZERO, BigDecimal.TEN));
        assertThrows(IllegalArgumentException.class, () -> service.update(admin(), new BigDecimal("-0.01"), BigDecimal.ZERO, BigDecimal.TEN));
        assertThrows(IllegalArgumentException.class, () -> service.update(admin(), BigDecimal.ZERO, BigDecimal.ZERO, null));
        verifyNoInteractions(locks);
    }
    @Test void updateCourseValidatesAllInputs() {
        User admin = admin();
        assertThrows(AccessDeniedException.class, () -> service.updateCourse(null, 1, BigDecimal.TEN, BigDecimal.ZERO));
        User student = new User(); student.setRole("student");
        assertThrows(AccessDeniedException.class, () -> service.updateCourse(student, 1, BigDecimal.TEN, BigDecimal.ZERO));
        for (Integer id : Arrays.asList(null, 0))
            assertThrows(IllegalArgumentException.class, () -> service.updateCourse(admin, id, BigDecimal.TEN, BigDecimal.ZERO));
        for (BigDecimal price : Arrays.asList(null, BigDecimal.ZERO, new BigDecimal("1000001"), new BigDecimal("1.001")))
            assertThrows(IllegalArgumentException.class, () -> service.updateCourse(admin, 1, price, BigDecimal.ZERO));
        var result = service.updateCourse(admin, 1, BigDecimal.TEN, BigDecimal.ZERO);
        assertEquals(1, result.get("courseId"));
        verify(locks).lockStudent(1);
        verify(audit).record(startsWith("course-policy-"), eq("course.policy"), eq(result));
    }
    @Test void missingOverrideAndTaxFallBackToDefaults() {
        when(audit.list("course.policy")).thenReturn(List.of(Map.of("courseId", 2, "price", "50"), Map.of("courseId", 3, "price", "60")));
        assertTrue(service.getAdminOverridePrice(1).isEmpty());
        assertEquals(new BigDecimal("0.18"), service.getTaxRateForCourse(null));
        assertEquals(new BigDecimal("0.18"), service.getTaxRateForCourse(2));
        assertEquals(new BigDecimal("499.00"), service.price(null));
    }
    @Test void snapshotWithoutOverridePreservesDefaultTax() {
        Course c = new Course(); c.setId(1);
        when(audit.list("course.policy")).thenReturn(List.of(Map.of("courseId", 2, "taxRate", "0.1")));
        service.snapshot("order", c);
        verify(audit).record(eq("policy-order-order"), eq("order.policy"), argThat(m -> new BigDecimal("0.18").equals(m.get("taxRate"))));
    }

}
