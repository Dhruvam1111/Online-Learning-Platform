package com.olp.service;

import com.olp.dto.ReconciliationReportResponse;
import com.olp.entity.*;
import com.olp.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReconciliationServiceTest {
    private PaymentRepository payments;
    private RefundRepository refunds;
    private PaymentAuditService audit;
    private ReconciliationService service;
    private User admin;

    @BeforeEach void setup() {
        payments = mock(PaymentRepository.class);
        refunds = mock(RefundRepository.class);
        audit = mock(PaymentAuditService.class);
        service = new ReconciliationService(payments, refunds, mock(InstructorEarningRepository.class));
        admin = new User(); admin.setRole("admin");
    }
    private static BigDecimal money(String v) { return new BigDecimal(v); }
    private Payment payment(String id, String status) {
        Payment p = new Payment(); p.setOrderId(id); p.setStatus(status);
        p.setAmount(money("100")); p.setPaymentId("pay_" + id); return p;
    }
    private void data(List<Payment> p, List<Refund> r) {
        when(payments.findAll()).thenReturn(p); when(refunds.findAll()).thenReturn(r);
    }
    private void equalMoney(String expected, BigDecimal actual) {
        assertEquals(0, money(expected).compareTo(actual));
    }
    @Test void rejectsUnauthorizedUsers() {
        User student = new User(); student.setRole("student");
        assertThrows(AccessDeniedException.class, () -> service.generateReconciliationReport(null));
        assertThrows(AccessDeniedException.class, () -> service.generateReconciliationReport(student));
        verifyNoInteractions(payments, refunds);
    }
    @Test void emptyLedgerIsBalanced() {
        data(List.of(), List.of());
        var result = service.generateReconciliationReport(admin);
        assertEquals("BALANCED", result.getStatus());
        assertEquals(0, result.getTotalOrdersCount());
        assertEquals(0, result.getUnresolvedDiscrepancies());
        equalMoney("0", result.getGrossCapturedVolume());
        assertNotNull(result.getGeneratedAt());
    }
    @Test void aggregatesOrdersAndProcessedRefunds() {
        Payment p = payment("a", "success");
        p.setWalletAmountUsed(money("20")); p.setPlatformFee(money("24"));
        p.setInstructorEarning(money("96")); p.setDiscountAmount(money("10"));
        p.setRefundStatus("refunded");
        Payment failed = payment("b", "failed");
        Payment created = payment("c", "created");
        data(List.of(p, failed, created), List.of(new Refund(p,"r1",money("60"),"processed","test"), new Refund(p,"r2",money("10"),"pending","test")));
        var result = service.generateReconciliationReport(admin);
        assertEquals(3, result.getTotalOrdersCount());
        assertEquals(1, result.getSuccessfulOrdersCount());
        assertEquals(1, result.getFailedOrdersCount());
        assertEquals(1, result.getRefundedOrdersCount());
        equalMoney("120", result.getGrossCapturedVolume());
        equalMoney("60", result.getTotalRefundedAmount());
        equalMoney("12", result.getNetPlatformRevenue());
        equalMoney("48", result.getTotalInstructorLiabilities());
        equalMoney("10", result.getTotalDiscountsGranted());
        equalMoney("20", result.getTotalWalletCreditsUsed());
        assertEquals("BALANCED", result.getStatus());
    }
    @Test void flagsMissingTokenAndHighRiskAndHandlesNullFields() {
        Payment p = payment("a", "success"); p.setPaymentId(null); p.setRiskScore(60);
        p.setWalletAmountUsed(null); p.setPlatformFee(null); p.setInstructorEarning(null); p.setDiscountAmount(null);
        Payment q = payment("b", "success"); q.setPaymentId(" "); q.setRiskScore(null);
        data(List.of(p,q),List.of());
        var result = service.generateReconciliationReport(admin);
        assertEquals("ATTENTION_REQUIRED", result.getStatus());
        assertEquals(3,result.getUnresolvedDiscrepancies());
        assertTrue(result.getDiscrepancyDetails().stream().anyMatch(s -> s.contains("high fraud risk")));
        equalMoney("200", result.getGrossCapturedVolume());
    }
    @Test void matchingJournalEntriesAreBalanced() {
        ReflectionTestUtils.setField(service,"audit",audit);
        Payment p = payment("a","success");
        Refund r = new Refund(p,"r1",money("10"),"processed","test");
        data(List.of(p),List.of(r));
        when(audit.list("gateway.capture")).thenReturn(List.of(Map.of("orderId","a","amount","100","currency","INR","providerCurrency","INR","providerAmount","100")));
        when(audit.list("order.settlement")).thenReturn(List.of(Map.of("orderId","a","providerCurrency","INR","providerAmount","100")));
        when(audit.list("gateway.refund")).thenReturn(List.of(Map.of("refundId","r1","orderId","a","amount","10")));
        var result = service.generateReconciliationReport(admin);
        assertEquals("BALANCED",result.getStatus());
        assertEquals(0,result.getUnresolvedDiscrepancies());
    }
    @Test void journalDetectsMissingAndMismatchedTransactions() {
        ReflectionTestUtils.setField(service,"audit",audit);
        Payment p = payment("a","success"); Payment q=payment("b","success");
        Refund r = new Refund(p,"r1",money("10"),"processed","test");
        Refund missing = new Refund(q,"r2",money("5"),"processed","test");
        data(List.of(p,q),List.of(r,missing));
        when(audit.list("order.settlement")).thenReturn(List.of(Map.of("orderId","a","providerCurrency","INR","providerAmount","100")));
        when(audit.list("gateway.capture")).thenReturn(List.of(Map.of("orderId","a","amount","90","currency","INR","providerCurrency","USD","providerAmount","100"),Map.of("orderId","unknown","amount","10","currency","INR")));
        when(audit.list("gateway.refund")).thenReturn(List.of(Map.of("refundId","r1","orderId","a","amount","9"),Map.of("refundId","unknown","orderId","a","amount","1")));
        var result = service.generateReconciliationReport(admin);
        assertEquals("ATTENTION_REQUIRED",result.getStatus());
        assertEquals(7,result.getUnresolvedDiscrepancies());
        assertTrue(result.getDiscrepancyDetails().contains("Missing simulated gateway capture: b"));
        assertTrue(result.getDiscrepancyDetails().contains("Missing simulated gateway refund: r2"));
    }
    @Test void configuredGatewayProvidesReports() {
        PaymentGateway gateway=mock(PaymentGateway.class);
        ReflectionTestUtils.setField(service,"audit",audit);
        ReflectionTestUtils.setField(service,"gateway",gateway);
        data(List.of(),List.of());
        when(gateway.captureReports()).thenReturn(List.of());
        when(gateway.refundReports()).thenReturn(List.of());
        assertEquals("BALANCED",service.generateReconciliationReport(admin).getStatus());
        verify(gateway).captureReports(); verify(gateway).refundReports();
        verify(audit,never()).list("gateway.capture");
    }
    @Test void zeroValueRefundDoesNotDivideByZero() {
        Payment p=payment("zero","success"); p.setAmount(BigDecimal.ZERO); p.setPlatformFee(null);
        data(List.of(p),List.of(new Refund(p,"r",BigDecimal.ZERO,"processed","test")));
        var result=service.generateReconciliationReport(admin);
        equalMoney("0",result.getNetPlatformRevenue());
        equalMoney("0",result.getTotalRefundedAmount());
    }
}
