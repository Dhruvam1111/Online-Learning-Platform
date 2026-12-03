package com.olp.service;

import com.olp.dto.RefundRequest;
import com.olp.entity.*;
import com.olp.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentEventActionsTest {
    private final PaymentRepository payments = mock(PaymentRepository.class);
    private final RefundRepository refunds = mock(RefundRepository.class);
    private final InstructorEarningRepository earnings = mock(InstructorEarningRepository.class);
    private final EnrollmentRepository enrollments = mock(EnrollmentRepository.class);
    private final WalletService wallets = mock(WalletService.class);
    private final EmailService email = mock(EmailService.class);
    private final PaymentEventActions actions = new PaymentEventActions(payments, refunds, earnings, enrollments, wallets, email);
    private final User student = new User();
    private final Course course = new Course();
    private final Payment payment = new Payment();
    private final InstructorEarning earning = new InstructorEarning();
    @BeforeEach void setup() {
        student.setId(1); student.setRole("student"); student.setEmail(null);
        course.setId(2); course.setTitle("Java");
        payment.setId(3); payment.setOrderId("OLP-123"); payment.setStudent(student); payment.setCourse(course);
        payment.setAmount(new BigDecimal("80.00")); payment.setWalletAmountUsed(new BigDecimal("20.00"));
        payment.setStatus("success"); payment.setCreatedAt(LocalDateTime.now().minusDays(1));
        earning.setId(4); earning.setPayment(payment); earning.setPayoutStatus("unpaid");
        when(payments.findByOrderIdForUpdate("OLP-123")).thenReturn(Optional.of(payment));
        when(earnings.findById(4)).thenReturn(Optional.of(earning));
        when(earnings.findByPaymentId(3)).thenReturn(List.of(earning));
    }
    private RefundRequest request(BigDecimal amount) { return new RefundRequest("OLP-123", amount,"Course issue"); }
    private Refund refund(String status, BigDecimal amount) {
        Refund r = new Refund(payment,"r1",amount,status,"Course issue");
        when(refunds.findByRazorpayRefundId("r1")).thenReturn(Optional.of(r));
        return r;
    }
    @Test void requestsFullRefundIncludingWallet() {
        var result = actions.requestRefund(student, request(null));
        assertEquals(new BigDecimal("100.00"),result.get("amount"));
        assertEquals("pending", payment.getRefundStatus());
        verify(refunds).save(argThat(r -> r.getAmount().compareTo(new BigDecimal("100")) == 0 && "pending".equals(r.getStatus())));
        verify(payments).save(payment);
    }
    @Test void adminCanRequestPartialRefundWithoutWallet() {
        User admin = new User(); admin.setRole("admin"); admin.setId(99);
        payment.setWalletAmountUsed(null);
        assertEquals(new BigDecimal("30.00"),actions.requestRefund(admin,request(new BigDecimal("30.00"))).get("amount"));
    }
    @Test void refundRequiresAuthorizedUserAndExistingOrder() {
        assertThrows(AccessDeniedException.class, () -> actions.requestRefund(null,request(null)));
        User other = new User(); other.setId(99); other.setRole("student");
        assertThrows(AccessDeniedException.class, () -> actions.requestRefund(other,request(null)));
        when(payments.findByOrderIdForUpdate("OLP-123")).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> actions.requestRefund(student,request(null)));
        verify(refunds, never()).save(any());
    }
    @ParameterizedTest @ValueSource(strings={"0","-1","1.001","101"})
    void invalidRefundAmountRejected(String amount) {
        assertThrows(IllegalArgumentException.class, () -> actions.requestRefund(student,request(new BigDecimal(amount))));
        verify(refunds, never()).save(any());
    }
    @Test void refundRequiresEligiblePurchase() {
        payment.setStatus("created");
        assertThrows(IllegalStateException.class, () -> actions.requestRefund(student,request(null)));
        payment.setStatus("success");
        when(refunds.existsByPaymentId(3)).thenReturn(true);
        assertThrows(IllegalStateException.class, () -> actions.requestRefund(student,request(null)));
    }
    @Test void processedRefundReturnsWalletShareAndRevokesEnrollment() {
        Refund r = refund("pending",new BigDecimal("50.00"));
        actions.refund(payment,"r1","processed");
        assertEquals("processed",r.getStatus()); assertEquals("refunded",payment.getRefundStatus());
        assertEquals(new BigDecimal("50.00"),payment.getRefundAmount());
        verify(wallets).creditWallet(student,new BigDecimal("10.00"),"Refund r1");
        verify(enrollments).deleteByStudentIdAndCourseId(1,2);
        assertEquals("halted",earning.getPayoutStatus());
        verify(earnings).save(earning); verify(refunds).save(r); verify(payments).save(payment);
    }
    @Test void failedRefundDoesNotRevokeAccess() {
        Refund r=refund("pending",BigDecimal.TEN);
        actions.refund(payment,"r1","failed");
        assertEquals("failed",r.getStatus()); assertEquals("failed",payment.getRefundStatus());
        verifyNoInteractions(wallets,enrollments);
        verify(refunds).save(r);
    }
    @Test void terminalRefundIsNotAppliedAgain() {
        Refund r=refund("processed",BigDecimal.TEN);
        actions.refund(payment,"r1","failed");
        assertEquals("processed",r.getStatus()); verify(refunds,never()).save(any());
        verify(payments,never()).save(any());
    }
    @Test void rejectsUnknownMismatchedAndZeroRefund() {
        assertThrows(IllegalArgumentException.class, () -> actions.refund(payment,"missing","processed"));
        Refund r=refund("pending",BigDecimal.ZERO);
        assertThrows(IllegalArgumentException.class, () -> actions.refund(payment,"r1","processed"));
        Payment other = new Payment(); other.setId(99); r.setPayment(other);
        assertThrows(IllegalArgumentException.class, () -> actions.refund(payment,"r1","failed"));
    }
    @Test void refundConfirmationRunsAfterCommit() {
        student.setEmail("student@example.test"); student.setName("Student");
        payment.setWalletAmountUsed(BigDecimal.ZERO);
        Refund r=refund("pending",BigDecimal.TEN);
        RoyaltyRefundService royalties=mock(RoyaltyRefundService.class);
        PaymentAuditService audit=mock(PaymentAuditService.class);
        ReflectionTestUtils.setField(actions,"royalties",royalties);
        ReflectionTestUtils.setField(actions,"audit",audit);
        TransactionSynchronizationManager.initSynchronization();
        try {
            actions.refund(payment,"r1","processed");
            verifyNoInteractions(email,wallets);
            verify(royalties).adjust(payment,r.getAmount(),"r1");
            verify(audit).record(eq("gateway-refund-r1"),eq("gateway.refund"),anyMap());
            TransactionSynchronizationManager.getSynchronizations().forEach(s -> s.afterCommit());
            verify(email).sendRefundConfirmationEmail("student@example.test","Student","Java","OLP-123","r1",BigDecimal.TEN,"Course issue");
        } finally { TransactionSynchronizationManager.clearSynchronization(); }
    }
    @Test void lateCaptureIsReversedOnceWithoutRevokingAccess() {
        payment.setStatus("expired");
        actions.reverseLateCapture(payment);
        assertEquals("refunded",payment.getRefundStatus());
        assertEquals(payment.getAmount(),payment.getRefundAmount());
        verify(refunds).save(argThat(r -> "processed".equals(r.getStatus()) && r.getRazorpayRefundId().startsWith("RFD-LATE-")));
        when(refunds.existsByPaymentId(3)).thenReturn(true);
        actions.reverseLateCapture(payment);
        verify(refunds,times(1)).save(any()); verifyNoInteractions(enrollments,wallets);
    }
    @Test void successfulOrderIsNotReversed() {
        actions.reverseLateCapture(payment); verify(refunds,never()).save(any());
    }
    @Test void payoutUpdatesOnceAndRejectsHolds() {
        actions.payout(payment,4,"paid"); assertEquals("paid",earning.getPayoutStatus());
        actions.payout(payment,4,"failed"); assertEquals("paid",earning.getPayoutStatus());
        verify(earnings,times(1)).save(earning);
        earning.setPayoutStatus("halted");
        assertThrows(IllegalStateException.class, () -> actions.payout(payment,4,"paid"));
        earning.setPayoutStatus("unpaid"); payment.setRefundStatus("pending");
        assertThrows(IllegalStateException.class, () -> actions.payout(payment,4,"paid"));
        payment.setStatus("failed");
        assertThrows(IllegalStateException.class, () -> actions.payout(payment,4,"paid"));
        assertThrows(IllegalArgumentException.class, () -> actions.payout(payment,99,"paid"));
        Payment other = new Payment(); other.setId(99); earning.setPayment(other);
        assertThrows(IllegalArgumentException.class, () -> actions.payout(payment,4,"paid"));
    }
    @ParameterizedTest @ValueSource(strings={"paid","unpaid"})
    void wonDisputeRestoresPreviousPayoutState(String initial) {
        earning.setPayoutStatus(initial);
        actions.dispute(payment,"chargeback.opened","");
        assertEquals("disputed",payment.getStatus());
        assertEquals(initial.equals("paid") ? "disputed_paid" : "disputed",earning.getPayoutStatus());
        actions.dispute(payment,"chargeback.resolved","won");
        assertEquals("success",payment.getStatus()); assertEquals(initial,earning.getPayoutStatus());
        verifyNoInteractions(enrollments);
    }
    @Test void lostDisputeRevokesEnrollment() {
        actions.dispute(payment,"chargeback.opened","");
        actions.dispute(payment,"chargeback.resolved","lost");
        assertEquals("charged_back",payment.getStatus()); assertEquals("reversed",earning.getPayoutStatus());
        verify(enrollments).deleteByStudentIdAndCourseId(1,2);
    }
    @Test void invalidAndOutOfOrderDisputesDoNotChangePayment() {
        assertThrows(IllegalArgumentException.class, () -> actions.dispute(payment,"chargeback.resolved","unknown"));
        actions.dispute(payment,"chargeback.resolved","won");
        payment.setStatus("failed"); actions.dispute(payment,"chargeback.opened","");
        assertEquals("failed",payment.getStatus()); verify(payments,never()).save(any());
    }
}
