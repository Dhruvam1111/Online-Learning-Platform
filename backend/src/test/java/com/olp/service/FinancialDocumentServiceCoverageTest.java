package com.olp.service;

import com.olp.entity.*;
import com.olp.repository.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FinancialDocumentServiceCoverageTest {
    private final PaymentAuditService audit = mock(PaymentAuditService.class);
    private final PaymentRepository payments = mock(PaymentRepository.class);
    private final PaymentPolicyService policies = mock(PaymentPolicyService.class);
    private final FinancialDocumentService service = new FinancialDocumentService(audit, payments, policies);
    private User user(int id, String role) {
        User u = new User("Test", "test@example.com", "hash", role, "active");
        u.setId(id); return u;
    }
    private static final String REF = "IMPS-SIM-test-123";
    @Test void statementRejectsUnauthorizedAndInvalidReference() {
        assertThrows(AccessDeniedException.class, () -> service.payoutStatement(null, REF));
        assertThrows(AccessDeniedException.class, () -> service.payoutStatement(user(1,"student"), REF));
        assertThrows(IllegalArgumentException.class, () -> service.payoutStatement(user(1,"admin"), null));
        assertThrows(IllegalArgumentException.class, () -> service.payoutStatement(user(1,"admin"), "invalid"));
        verifyNoInteractions(audit);
    }
    @Test void ownerAndAdminCanReadEscapedStatement() {
        when(audit.get(REF)).thenReturn(Map.of("instructorId", 7, "amount", new BigDecimal("100.00"), "account", "<test>", "recordedAt", "2026-01-01"));
        String html = service.payoutStatement(user(7,"instructor"), REF);
        assertTrue(html.contains(REF));
        assertTrue(html.contains("&lt;test&gt;"));
        assertTrue(html.contains("100.00"));
        assertTrue(service.payoutStatement(user(99,"admin"), REF).contains(REF));
        assertThrows(AccessDeniedException.class, () -> service.payoutStatement(user(8,"instructor"), REF));
    }
    private Payment payment(User instructor, String status, BigDecimal fee) {
        Course course = new Course(); course.setInstructor(instructor);
        Payment p = new Payment(); p.setCourse(course); p.setStatus(status);
        p.setPlatformFee(fee); p.setInvoiceNumber("INV-1");
        when(payments.findByOrderId("order1")).thenReturn(Optional.of(p));
        return p;
    }
    @Test void commissionRejectsMissingOrderAndUnauthorizedUser() {
        when(payments.findByOrderId("missing")).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.commissionInvoice(user(1,"admin"), "missing"));
        payment(user(7,"instructor"), "success", BigDecimal.TEN);
        assertThrows(AccessDeniedException.class, () -> service.commissionInvoice(null,"order1"));
        assertThrows(AccessDeniedException.class, () -> service.commissionInvoice(user(8,"instructor"),"order1"));
        payment(null,"success",BigDecimal.TEN);
        assertThrows(AccessDeniedException.class, () -> service.commissionInvoice(user(8,"instructor"),"order1"));
    }
    @Test void commissionRequiresSettlementAndFee() {
        User owner = user(7,"instructor");
        payment(owner,"success",null);
        assertThrows(IllegalStateException.class, () -> service.commissionInvoice(owner,"order1"));
        payment(owner,"pending",BigDecimal.TEN);
        assertThrows(IllegalStateException.class, () -> service.commissionInvoice(owner,"order1"));
    }
    @Test void commissionCalculatesBaseAndTax() {
        User owner = user(7,"instructor");
        Payment p = payment(owner,"success",new BigDecimal("118.00"));
        when(policies.forOrder("order1")).thenReturn(Map.of());
        String html = service.commissionInvoice(owner,"order1");
        assertTrue(html.contains("COM-INV-1"));
        assertTrue(html.contains("100.00"));
        assertTrue(html.contains("18.00"));
        assertTrue(html.contains("none"));
        p.setRefundStatus("refunded");
        assertTrue(service.commissionInvoice(user(1,"admin"),"order1").contains("refunded"));
        p.getCourse().setInstructor(null);
        assertTrue(service.commissionInvoice(user(1,"admin"),"order1").contains("unassigned"));
    }
}
