package com.olp.service;

import com.olp.entity.*;
import com.olp.repository.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.util.ReflectionTestUtils;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RoyaltyRefundServiceTest {
    private final InstructorEarningRepository earnings=mock(InstructorEarningRepository.class);
    private final WalletRepository locks=mock(WalletRepository.class);
    private final PaymentAuditService audit=mock(PaymentAuditService.class);
    private final RoyaltyRefundService service=new RoyaltyRefundService(earnings,locks,audit);
    private final Payment payment=new Payment();
    private final InstructorEarning earning=new InstructorEarning();
    @BeforeEach void setup() {
        User instructor=new User(); instructor.setId(8);
        payment.setId(3); payment.setOrderId("OLP-123"); payment.setAmount(new BigDecimal("80.00"));
        payment.setWalletAmountUsed(new BigDecimal("20.00")); payment.setPlatformFee(new BigDecimal("20.00"));
        earning.setId(4); earning.setInstructor(instructor); earning.setPayment(payment); earning.setPayoutStatus("unpaid");
        when(earnings.findByPaymentId(3)).thenReturn(List.of(earning));
    }
    private void money(String expected, BigDecimal actual) { assertEquals(0,new BigDecimal(expected).compareTo(actual)); }
    @Test void repeatedAdjustmentIsIgnored() {
        when(audit.exists("royalty-adjustment-r1")).thenReturn(true);
        service.adjust(payment,BigDecimal.TEN,"r1");
        verifyNoInteractions(earnings,locks); verify(audit,never()).record(anyString(),anyString(),anyMap());
    }
    @Test void partialRefundReducesUnpaidRoyaltyProportionally() {
        service.adjust(payment,new BigDecimal("50.00"),"r1");
        money("50",earning.getGrossAmount()); money("10",earning.getPlatformCommission()); money("40",earning.getNetInstructorEarning());
        assertEquals("unpaid",earning.getPayoutStatus()); verify(locks).lockStudent(8); verify(earnings).save(earning);
        verify(audit).record(eq("royalty-adjustment-r1"),eq("royalty.refund"),argThat(m -> new BigDecimal("40.00").equals(m.get("refundedRoyalty"))));
    }
    @Test void fullUnpaidRefundMarksEarningRefunded() {
        service.adjust(payment,new BigDecimal("100.00"),"r1");
        money("0",earning.getNetInstructorEarning()); assertEquals("refunded",earning.getPayoutStatus());
        verify(audit,never()).record(eq("royalty-debt-r1"),anyString(),anyMap());
    }
    @ParameterizedTest @ValueSource(strings={"paid","disputed_paid","refunded_paid"})
    void paidRoyaltyCreatesDebt(String status) {
        earning.setPayoutStatus(status); service.adjust(payment,new BigDecimal("50.00"),"r1");
        assertEquals("paid",earning.getPayoutStatus()); money("40",earning.getNetInstructorEarning());
        verify(audit).record(eq("royalty-debt-r1"),eq("royalty.debt"),argThat(m -> new BigDecimal("40.00").equals(m.get("amount"))));
    }
    @Test void fullPaidRefundMarksEarningRefundedPaid() {
        earning.setPayoutStatus("paid"); service.adjust(payment,new BigDecimal("100.00"),"r1");
        assertEquals("refunded_paid",earning.getPayoutStatus()); money("0",earning.getNetInstructorEarning());
    }
    @Test void haltedUnpaidEarningRemainsHaltedWithoutMatchingSettlement() {
        earning.setPayoutStatus("halted");
        when(audit.list("payout.settled")).thenReturn(List.of(Map.of("earningIds","invalid"),Map.of("earningIds",List.of("4",99))));
        service.adjust(payment,new BigDecimal("50.00"),"r1"); assertEquals("halted",earning.getPayoutStatus());
    }
    @Test void haltedPreviouslySettledEarningCreatesDebt() {
        earning.setPayoutStatus("halted");
        when(audit.list("payout.settled")).thenReturn(List.of(Map.of("earningIds",List.of(4))));
        service.adjust(payment,new BigDecimal("50.00"),"r1"); assertEquals("paid",earning.getPayoutStatus());
        verify(audit).record(eq("royalty-debt-r1"),eq("royalty.debt"),anyMap());
    }
    @Test void missingFeeAndWalletAreTreatedAsZero() {
        payment.setPlatformFee(null); payment.setWalletAmountUsed(null);
        service.adjust(payment,BigDecimal.TEN,"r1");
        money("70",earning.getNetInstructorEarning()); money("0",earning.getPlatformCommission());
    }
    @Test void debtCountsOnlyMatchingInstructorAndNeverBecomesNegative() {
        when(audit.list("royalty.debt")).thenReturn(List.of(Map.of("instructorId",8,"amount","70"),Map.of("instructorId",9,"amount","1000")));
        when(audit.list("royalty.recovered")).thenReturn(List.of(Map.of("instructorId",8,"amount","20"),Map.of("instructorId",9,"amount","1")));
        money("50",service.debt(8));
        when(audit.list("royalty.recovered")).thenReturn(List.of(Map.of("instructorId",8,"amount","100")));
        money("0",service.debt(8));
    }
    @Test void recoveryRecordsOnlyPositiveAmount() {
        service.recovered(8,"p1",BigDecimal.ZERO); service.recovered(8,"p1",BigDecimal.ONE.negate());
        verifyNoInteractions(audit);
        service.recovered(8,"p1",BigDecimal.TEN);
        verify(audit).record("royalty-recovered-p1","royalty.recovered",Map.of("instructorId",8,"reference","p1","amount",BigDecimal.TEN));
    }
    @Test void repairRequiresDependencies() {
        assertThrows(IllegalStateException.class,service::repairProcessedRefunds);
        ReflectionTestUtils.setField(service,"refunds",mock(RefundRepository.class));
        assertThrows(IllegalStateException.class,service::repairProcessedRefunds);
    }
    @Test void repairAdjustsOnlyProcessedUnjournaledRefundsWithEarnings() {
        RefundRepository refunds=mock(RefundRepository.class); EntityManager em=mock(EntityManager.class);
        ReflectionTestUtils.setField(service,"refunds",refunds); ReflectionTestUtils.setField(service,"entityManager",em);
        Refund pending=new Refund(payment,"pending",BigDecimal.TEN,"pending","test");
        Refund done=new Refund(payment,"done",BigDecimal.TEN,"processed","test");
        Refund fresh=new Refund(payment,"fresh",BigDecimal.TEN,"processed","test");
        Payment noEarnings=new Payment(); noEarnings.setId(99);
        Refund absent=new Refund(noEarnings,"absent",BigDecimal.TEN,"processed","test");
        when(refunds.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(pending,done,absent,fresh));
        when(audit.exists("royalty-adjustment-done")).thenReturn(true);
        when(em.find(Payment.class,3,LockModeType.PESSIMISTIC_WRITE)).thenReturn(payment);
        when(em.find(Payment.class,99,LockModeType.PESSIMISTIC_WRITE)).thenReturn(noEarnings);
        when(earnings.findByPaymentId(99)).thenReturn(List.of());
        assertEquals(1,service.repairProcessedRefunds()); money("72",earning.getNetInstructorEarning());
        verify(em).refresh(payment); verify(earnings).save(earning);
        verify(audit).record(eq("royalty-adjustment-fresh"),eq("royalty.refund"),anyMap());
    }
}
