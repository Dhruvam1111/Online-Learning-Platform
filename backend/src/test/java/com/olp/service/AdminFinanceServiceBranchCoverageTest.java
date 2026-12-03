package com.olp.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.olp.entity.Course;
import com.olp.entity.InstructorEarning;
import com.olp.entity.Payment;
import com.olp.entity.Refund;
import com.olp.entity.User;
import com.olp.repository.InstructorEarningRepository;
import com.olp.repository.PaymentRepository;
import com.olp.repository.RefundRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AdminFinanceServiceBranchCoverageTest {

    @Mock private PaymentRepository paymentRepository;
    @Mock private RefundRepository refundRepository;
    @Mock private InstructorEarningRepository earningRepository;
    @Mock private ExceptionalRefundService exceptionalRefundService;
    @Mock private PaymentPolicyService paymentPolicyService;
    @Mock private InstructorPayoutService instructorPayoutService;
    @Mock private AdminAuditService adminAuditService;

    private AdminFinanceService service;

    @BeforeEach
    void setUp() {
        service = new AdminFinanceService(
                paymentRepository, refundRepository, earningRepository,
                exceptionalRefundService, paymentPolicyService, instructorPayoutService, adminAuditService);
    }

    @Test
    void getAllTransactions_nullAssociationsAndFilters() {
        User stu = new User("Alice", "alice@olp.com", "pw", "student");
        stu.setId(1);
        User inst = new User("Bob", "bob@olp.com", "pw", "instructor");
        inst.setId(2);
        Course course = new Course();
        course.setId(10);
        course.setTitle("Java");

        // Payment with null student/course vs populated
        Payment pNull = new Payment("ORD-1", null, null, BigDecimal.TEN, "INR");
        pNull.setStatus(null);
        Payment pFull = new Payment("ORD-2", stu, course, BigDecimal.TEN, "INR");
        pFull.setStatus("COMPLETED");
        when(paymentRepository.findAll()).thenReturn(List.of(pNull, pFull));

        // Refund with null payment, payment with null student/course, full payment
        Refund rNoPay = new Refund();
        rNoPay.setId(1);
        rNoPay.setRazorpayRefundId("RF-1");
        rNoPay.setPayment(null);
        rNoPay.setStatus("PENDING");

        Refund rPayNoStu = new Refund();
        rPayNoStu.setId(2);
        rPayNoStu.setRazorpayRefundId("RF-2");
        rPayNoStu.setPayment(pNull);
        rPayNoStu.setStatus("PROCESSED");

        Refund rFull = new Refund();
        rFull.setId(3);
        rFull.setRazorpayRefundId("RF-3");
        rFull.setPayment(pFull);
        rFull.setStatus("PROCESSED");
        when(refundRepository.findAll()).thenReturn(List.of(rNoPay, rPayNoStu, rFull));

        // InstructorEarning with null instructor/course vs populated
        InstructorEarning eNull = new InstructorEarning();
        eNull.setId(1);
        eNull.setPayoutStatus("UNPAID");
        InstructorEarning eFull = new InstructorEarning();
        eFull.setId(2);
        eFull.setInstructor(inst);
        eFull.setCourse(course);
        eFull.setPayoutStatus("PAID");
        when(earningRepository.findAll()).thenReturn(List.of(eNull, eFull));

        // Blank filters -> returns all 7
        assertEquals(7, service.getAllTransactions("   ", "   ", "   ").size());

        // Type + status filters
        assertEquals(1, service.getAllTransactions("PAYMENT", "completed", null).size());
        assertEquals(2, service.getAllTransactions("REFUND", "processed", null).size());
        assertEquals(2, service.getAllTransactions("PAYOUT", "paid", null).size());

        // Search matching referenceId, userName, userEmail, courseTitle, and non-matching
        assertEquals(1, service.getAllTransactions(null, null, "rf-1").size());
        assertEquals(2, service.getAllTransactions(null, null, "alice").size());
        assertEquals(2, service.getAllTransactions(null, null, "alice@olp.com").size());
        assertEquals(3, service.getAllTransactions(null, null, "java").size());
        assertEquals(0, service.getAllTransactions(null, null, "nonexistent").size());
    }
}
