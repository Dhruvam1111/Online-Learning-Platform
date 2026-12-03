package com.olp.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import com.olp.dto.CreatePaymentOrderRequest;
import com.olp.entity.Course;
import com.olp.entity.CourseStatus;
import com.olp.entity.DiscountType;
import com.olp.entity.Payment;
import com.olp.entity.User;
import com.olp.exception.PaymentOrderExpiredException;
import com.olp.repository.CourseRepository;
import com.olp.repository.EnrollmentRepository;
import com.olp.repository.InstructorEarningRepository;
import com.olp.repository.PaymentRepository;
import com.olp.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PaymentServiceBranchCoverageTest {

    @Mock private PaymentRepository paymentRepository;
    @Mock private CourseRepository courseRepository;
    @Mock private EnrollmentRepository enrollmentRepository;
    @Mock private InstructorEarningRepository instructorEarningRepository;
    @Mock private CouponService couponService;
    @Mock private EmailService emailService;
    @Mock private InvoiceService invoiceService;
    @Mock private UserRepository userRepository;
    @Mock private WalletService walletService;
    @Mock private FraudDetectionService fraudDetectionService;

    private PaymentService fullService;
    private PaymentService bareService;
    private User student;
    private Course course;

    @BeforeEach
    void setUp() {
        fullService = new PaymentService(
                paymentRepository, courseRepository, enrollmentRepository, instructorEarningRepository,
                couponService, emailService, invoiceService, userRepository, walletService
        );
        ReflectionTestUtils.setField(fullService, "fraud", fraudDetectionService);

        bareService = new PaymentService(
                paymentRepository, courseRepository, enrollmentRepository, instructorEarningRepository,
                couponService, emailService, invoiceService, userRepository
        );

        student = new User();
        student.setId(10);
        student.setName("Alice");
        student.setEmail("alice@olp.com");
        student.setRole("student");

        course = new Course();
        course.setId(100);
        course.setTitle("Java");
        course.setStatus(CourseStatus.PUBLISHED);
        course.setPrice(BigDecimal.valueOf(500));

        when(courseRepository.findById(100)).thenReturn(Optional.of(course));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> {
            Payment p = inv.getArgument(0);
            if (p.getId() == null) p.setId(1);
            return p;
        });
    }

    @AfterEach
    void clearAuth() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void initializeOrder_limitDiscountWalletAndAuditBranches() {
        // enrollmentLimit == 0, blank currency, blank couponCode, discountValue == 0
        course.setEnrollmentLimit(0);
        course.setDiscountType(DiscountType.FIXED);
        course.setDiscountValue(BigDecimal.ZERO);

        CreatePaymentOrderRequest req = new CreatePaymentOrderRequest();
        req.setCourseId(100);
        req.setCurrency("   ");
        req.setCouponCode("   ");
        req.setPaymentMethod("   ");
        req.setUseWallet(true);
        req.setPolicyAcceptedVersion(CheckoutPolicy.VERSION);

        var risk = new FraudDetectionService.RiskAssessment(10, "LOW", List.of());
        when(fraudDetectionService.evaluateRisk(any(), any())).thenReturn(risk);
        when(walletService.debitWallet(any(), any(), any())).thenReturn(BigDecimal.ZERO);

        assertNotNull(fullService.createPaymentOrder(student, req));

        // bareService (walletService == null, fraud == null, audit == null) + FIXED discount with future start / past end
        course.setDiscountValue(BigDecimal.valueOf(50));
        course.setDiscountStartDate(LocalDateTime.now().plusDays(1));
        assertNotNull(bareService.createPaymentOrder(student, req));

        course.setDiscountStartDate(LocalDateTime.now().minusDays(2));
        course.setDiscountEndDate(LocalDateTime.now().minusDays(1));
        assertNotNull(bareService.createPaymentOrder(student, req));

        course.setDiscountEndDate(LocalDateTime.now().plusDays(1));
        assertNotNull(bareService.createPaymentOrder(student, req));

        // Enrollment limit reached
        course.setEnrollmentLimit(5);
        when(enrollmentRepository.countByCourseId(100)).thenReturn(5L);
        assertThrows(IllegalStateException.class, () -> fullService.createPaymentOrder(student, req));
    }

    @Test
    void confirmCloseAndOrderStatus_branches() {
        // anonymousUser in SecurityContext skips assertPaymentOwnership
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("anonymousUser", null, List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS"))));

        Payment expiredPay = new Payment("ORD-1", student, course, BigDecimal.valueOf(500), "INR");
        expiredPay.setStatus("created");
        expiredPay.setCreatedAt(LocalDateTime.now().minusMinutes(30));
        expiredPay.setWalletAmountUsed(BigDecimal.ZERO);
        when(paymentRepository.findByOrderIdForUpdate("ORD-1")).thenReturn(Optional.of(expiredPay));
        assertThrows(PaymentOrderExpiredException.class, () -> fullService.confirmPayment("ORD-1", "UPI"));

        // closeUnpaidOrder when status is "expired" -> returns immediately
        assertEquals("expired", fullService.failPayment("ORD-1").getStatus());

        // closeUnpaidOrder when status is "created" and walletAmountUsed == 0
        expiredPay.setStatus("created");
        assertEquals("failed", fullService.cancelPayment("ORD-1").getStatus());

        // getOrderStatus when expired with walletAmountUsed > 0 on fullService vs bareService
        expiredPay.setStatus("created");
        expiredPay.setWalletAmountUsed(BigDecimal.TEN);
        Map<String, Object> st1 = fullService.getOrderStatus("ORD-1");
        assertEquals("expired", st1.get("status"));

        expiredPay.setWalletAmountUsed(BigDecimal.TEN);
        Map<String, Object> st2 = bareService.getOrderStatus("ORD-1");
        assertEquals("expired", st2.get("status"));

        // confirmPayment enrollment limit reached during settlement
        Payment validPay = new Payment("ORD-2", student, course, BigDecimal.valueOf(500), "INR");
        validPay.setStatus("created");
        validPay.setCouponCode("   ");
        validPay.setCreatedAt(LocalDateTime.now());
        when(paymentRepository.findByOrderIdForUpdate("ORD-2")).thenReturn(Optional.of(validPay));
        course.setEnrollmentLimit(1);
        when(enrollmentRepository.existsByStudentIdAndCourseId(10, 100)).thenReturn(false);
        when(enrollmentRepository.countByCourseId(100)).thenReturn(1L);
        assertThrows(IllegalStateException.class, () -> fullService.confirmPayment("ORD-2", "UPI"));
    }

    @Test
    void assertPaymentOwnership_allBranches() {
        Payment p = new Payment("ORD-3", student, course, BigDecimal.TEN, "INR");

        // admin authority without ROLE_ prefix
        Authentication adminAuth = new UsernamePasswordAuthenticationToken("adm", null, List.of(new SimpleGrantedAuthority("admin")));
        fullService.assertPaymentOwnership(adminAuth, p);

        // User principal with null id & matching email
        User sameEmailNullId = new User();
        sameEmailNullId.setId(null);
        sameEmailNullId.setEmail("ALICE@OLP.COM");
        Authentication uAuth = new UsernamePasswordAuthenticationToken(sameEmailNullId, null, List.of(new SimpleGrantedAuthority("ROLE_STUDENT")));
        fullService.assertPaymentOwnership(uAuth, p);

        // User principal with null email -> AccessDeniedException
        sameEmailNullId.setEmail(null);
        assertThrows(AccessDeniedException.class, () -> fullService.assertPaymentOwnership(uAuth, p));

        // User principal when payment.getStudent() == null
        Payment noStudentPay = new Payment("ORD-4", null, course, BigDecimal.TEN, "INR");
        fullService.assertPaymentOwnership(uAuth, noStudentPay);

        // String principal (not User): matching email vs mismatching email
        Authentication strMatch = new UsernamePasswordAuthenticationToken("alice@olp.com", null, List.of());
        fullService.assertPaymentOwnership(strMatch, p);

        Authentication strMismatch = new UsernamePasswordAuthenticationToken("bob@olp.com", null, List.of());
        assertThrows(AccessDeniedException.class, () -> fullService.assertPaymentOwnership(strMismatch, p));

        // String principal when student email is null
        student.setEmail(null);
        fullService.assertPaymentOwnership(strMismatch, p);
    }
}
