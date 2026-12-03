package com.olp.service;

import com.olp.dto.AdminTransactionRecordResponse;
import com.olp.dto.PaymentSimulationDtos.*;
import com.olp.entity.*;
import com.olp.repository.InstructorEarningRepository;
import com.olp.repository.PaymentRepository;
import com.olp.repository.RefundRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AdminFinanceServiceCoverageTest {

    private final PaymentRepository paymentRepo = mock(PaymentRepository.class);
    private final RefundRepository refundRepo = mock(RefundRepository.class);
    private final InstructorEarningRepository earningRepo = mock(InstructorEarningRepository.class);
    private final ExceptionalRefundService refundSvc = mock(ExceptionalRefundService.class);
    private final PaymentPolicyService policySvc = mock(PaymentPolicyService.class);
    private final InstructorPayoutService payoutSvc = mock(InstructorPayoutService.class);
    private final AdminAuditService auditSvc = mock(AdminAuditService.class);
    private final User admin = new User();

    private AdminFinanceService fullService() {
        return new AdminFinanceService(paymentRepo, refundRepo, earningRepo, refundSvc, policySvc, payoutSvc, auditSvc);
    }

    private AdminFinanceService minimalService() {
        return new AdminFinanceService(paymentRepo, refundRepo, earningRepo, null, null, null, null);
    }

    @Test
    void getAllTransactionsCoversFiltersSearchAndNullRelations() {
        AdminFinanceService svc = fullService();

        User u = new User();
        u.setId(1);
        u.setName("Alice");
        u.setEmail("alice@test.com");
        Course c = new Course();
        c.setId(10);
        c.setTitle("Java 101");

        Payment p1 = new Payment();
        p1.setOrderId("ORD-1");
        p1.setStudent(u);
        p1.setCourse(c);
        p1.setAmount(BigDecimal.TEN);
        p1.setCurrency("INR");
        p1.setStatus("success");

        Payment p2 = new Payment();
        p2.setOrderId("ORD-2");
        p2.setStatus(null);

        Refund r1 = new Refund();
        r1.setPayment(p1);
        r1.setAmount(BigDecimal.ONE);
        r1.setStatus("processed");

        InstructorEarning e1 = new InstructorEarning();
        e1.setInstructor(u);
        e1.setCourse(c);
        e1.setNetInstructorEarning(BigDecimal.TEN);
        e1.setPayoutStatus("unpaid");

        when(paymentRepo.findAll()).thenReturn(List.of(p1, p2));
        when(refundRepo.findAll()).thenReturn(List.of(r1));
        when(earningRepo.findAll()).thenReturn(List.of(e1));

        assertEquals(4, svc.getAllTransactions(null, null, null).size());
        assertEquals(1, svc.getAllTransactions("PAYMENT", "success", "ord-1").size());
        assertEquals(1, svc.getAllTransactions("PAYMENT", "success", "alice@test.com").size());
        assertEquals(1, svc.getAllTransactions("PAYMENT", "success", "java 101").size());
        assertEquals(1, svc.getAllTransactions("PAYMENT", "success", "alice").size());
        assertEquals(0, svc.getAllTransactions("PAYMENT", "success", "nomatch").size());
        assertEquals(1, svc.getAllTransactions("REFUND", "processed", null).size());
        assertEquals(1, svc.getAllTransactions("PAYOUT", "unpaid", null).size());
    }

    @Test
    void exceptionalRefundPolicyAndPayoutEndpointsCoverAllBranches() {
        AdminFinanceService full = fullService();
        AdminFinanceService min = minimalService();

        // Null service guards
        assertThrows(IllegalStateException.class, () -> min.getExceptionalRefundQueue(admin, "pending", "", 0, 20));
        assertThrows(IllegalStateException.class, () -> min.decideExceptionalRefund(admin, "r1", "APPROVE", "ok", BigDecimal.TEN));
        assertThrows(IllegalStateException.class, () -> min.getPricingPolicy());
        assertThrows(IllegalStateException.class, () -> min.updatePricingPolicy(admin, new PaymentPolicyUpdateRequest(BigDecimal.TEN, BigDecimal.ONE, BigDecimal.ZERO)));
        assertThrows(IllegalStateException.class, () -> min.settlePayout(admin, 1));
        assertThrows(IllegalStateException.class, () -> min.haltPayout(admin, 1, "reason"));
        assertThrows(IllegalStateException.class, () -> min.unhaltPayout(admin, 1, "reason"));

        // Delegations with audit
        when(refundSvc.queue(admin, "pending", "", 0, 20)).thenReturn(null);
        assertNull(full.getExceptionalRefundQueue(admin, "pending", "", 0, 20));

        when(refundSvc.decide(admin, "r1", "APPROVE", "ok", BigDecimal.TEN)).thenReturn(Map.of("ok", true));
        assertEquals(Map.of("ok", true), full.decideExceptionalRefund(admin, "r1", "APPROVE", "ok", BigDecimal.TEN));

        when(policySvc.current()).thenReturn(Map.of("commissionRate", 20));
        assertEquals(20, full.getPricingPolicy().get("commissionRate"));

        assertThrows(IllegalArgumentException.class, () -> full.updatePricingPolicy(admin, null));
        PaymentPolicyUpdateRequest polReq = new PaymentPolicyUpdateRequest(BigDecimal.TEN, BigDecimal.ONE, BigDecimal.ZERO);
        when(policySvc.update(admin, BigDecimal.TEN, BigDecimal.ONE, BigDecimal.ZERO)).thenReturn(Map.of("ok", true));
        assertEquals(Map.of("ok", true), full.updatePricingPolicy(admin, polReq));

        assertEquals("1", full.settlePayout(admin, 1).get("earningId"));
        assertEquals("halted", full.haltPayout(admin, 1, null).get("status"));
        assertEquals("halted", full.haltPayout(admin, 1, "  ").get("status"));
        assertEquals("halted", full.haltPayout(admin, 1, "dispute").get("status"));
        assertEquals("unpaid", full.unhaltPayout(admin, 1, "resolved").get("status"));

        // Also test without auditService (adminAuditService == null)
        AdminFinanceService noAudit = new AdminFinanceService(paymentRepo, refundRepo, earningRepo, refundSvc, policySvc, payoutSvc, null);
        noAudit.decideExceptionalRefund(admin, "r1", "APPROVE", "ok", BigDecimal.TEN);
        noAudit.updatePricingPolicy(admin, polReq);
        noAudit.settlePayout(admin, 1);
        noAudit.haltPayout(admin, 1, "hold");
        noAudit.unhaltPayout(admin, 1, "clear");
    }
}
