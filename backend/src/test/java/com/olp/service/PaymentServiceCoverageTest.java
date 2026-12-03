package com.olp.service;

import com.olp.dto.CreatePaymentOrderRequest;
import com.olp.entity.*;
import com.olp.exception.*;
import com.olp.repository.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.data.domain.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentServiceCoverageTest {
    PaymentRepository payments = mock(PaymentRepository.class);
    CourseRepository courses = mock(CourseRepository.class);
    EnrollmentRepository enrollments = mock(EnrollmentRepository.class);
    InstructorEarningRepository earnings = mock(InstructorEarningRepository.class);
    CouponService coupons = mock(CouponService.class);
    EmailService email = mock(EmailService.class);
    InvoiceService invoices = mock(InvoiceService.class);
    UserRepository users = mock(UserRepository.class);
    WalletService wallet = mock(WalletService.class);
    PaymentService service = new PaymentService(payments, courses, enrollments, earnings, coupons, email, invoices, users, wallet);
    User student = user(1,"student");
    User instructor = user(2,"instructor");
    User admin = user(3,"admin");
    Course course = new Course();
    CreatePaymentOrderRequest request = new CreatePaymentOrderRequest(8, BigDecimal.ONE, "INR");
    Payment payment;

    static User user(int id, String role) {
        User u = new User("User " + id, "u" + id + "@example.test", "hash", role, "active");
        u.setId(id); return u;
    }
    static BigDecimal money(String value) { return new BigDecimal(value); }
    @BeforeEach void setUp() {
        SecurityContextHolder.clearContext();
        course.setId(8); course.setTitle("Design"); course.setInstructor(instructor);
        course.setStatus(CourseStatus.PUBLISHED); course.setPrice(money("100.00"));
        payment = new Payment("order-1", student, course, money("100.00"), "INR");
        payment.setId(9); payment.setCreatedAt(LocalDateTime.now());
        when(courses.findById(8)).thenReturn(Optional.of(course));
        when(payments.findByOrderIdForUpdate("order-1")).thenReturn(Optional.of(payment));
        when(payments.save(any(Payment.class))).thenAnswer(i -> { Payment p=i.getArgument(0); if(p.getId()==null) p.setId(9); return p; });
    }
    @AfterEach void clear() { SecurityContextHolder.clearContext(); }
    @Test void rejectsUnauthorizedBuyer() {
        assertThrows(AccessDeniedException.class, () -> service.createPaymentOrder(null,request));
        assertThrows(AccessDeniedException.class, () -> service.createPaymentOrder(instructor,request));
        verifyNoInteractions(payments);
    }
    @Test void rejectsMissingUnpublishedOrFullCourse() {
        when(courses.findById(8)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.createPaymentOrder(student,request));
        when(courses.findById(8)).thenReturn(Optional.of(course)); course.setStatus(CourseStatus.DRAFT);
        assertThrows(IllegalStateException.class, () -> service.createPaymentOrder(student,request));
        course.setStatus(CourseStatus.PUBLISHED); course.setEnrollmentLimit(1);
        when(enrollments.countByCourseId(8)).thenReturn(1L);
        assertThrows(IllegalStateException.class, () -> service.createPaymentOrder(student,request));
        verifyNoInteractions(payments);
    }
    @Test void createsOrderUsingServerPriceAndDefaultCurrency() {
        request.setCurrency(" "); request.setPaymentMethod("debit card");
        var r=service.createPaymentOrder(student,request);
        assertEquals(money("100.00"),r.getAmount()); assertEquals(10000L,r.getAmountInPaise());
        assertEquals("INR",r.getCurrency()); assertEquals("created",r.getStatus());
        assertTrue(r.getOrderId().startsWith("OLP-"));
        verify(payments,times(2)).save(argThat(p -> "Card".equals(p.getPaymentMethod())));
    }
    @Test void foreignCheckoutCurrencyRejected() {
        request.setCurrency("USD");
        assertThrows(IllegalArgumentException.class, () -> service.createPaymentOrder(student,request));
    }
    @Test void appliesCouponAndPartialWallet() {
        request.setCouponCode("SALE"); request.setUseWallet(true);
        when(coupons.validateAndApply("SALE",money("100.00"),student)).thenReturn(Map.of("discountAmount",money("20.00"),"couponCode","SALE"));
        when(wallet.debitWallet(eq(student),eq(money("80.00")),anyString())).thenReturn(money("30.00"));
        var r=service.createPaymentOrder(student,request);
        assertEquals(money("50.00"),r.getAmount()); assertEquals(money("30.00"),r.getWalletAmountUsed());
        assertEquals("SALE",r.getCouponCode());
    }
    @Test void appliesCourseDiscountsOnlyWhenActive() {
        course.setDiscountType(DiscountType.PERCENTAGE); course.setDiscountValue(money("25"));
        assertEquals(money("75.00"),service.createPaymentOrder(student,request).getAmount());
        course.setDiscountType(DiscountType.FIXED); course.setDiscountValue(money("10.00"));
        assertEquals(money("90.00"),service.createPaymentOrder(student,request).getAmount());
        course.setDiscountStartDate(LocalDateTime.now().plusDays(1));
        assertEquals(money("100.00"),service.createPaymentOrder(student,request).getAmount());
        course.setDiscountStartDate(LocalDateTime.now().minusDays(2)); course.setDiscountEndDate(LocalDateTime.now().minusDays(1));
        assertEquals(money("100.00"),service.createPaymentOrder(student,request).getAmount());
    }
    @Test void walletOnlyPurchaseEnrollsImmediately() {
        request.setUseWallet(true);
        when(wallet.debitWallet(eq(student),eq(money("100.00")),anyString())).thenReturn(money("100.00"));
        var r=service.createPaymentOrder(student,request);
        assertEquals(0,r.getAmount().signum()); assertEquals("success",r.getStatus());
        verify(enrollments).save(any(Enrollment.class)); verify(earnings).save(any(InstructorEarning.class));
    }
    @Test void confirmsCreatedOrderAndSplitsRevenue() {
        var r=service.confirmPayment("order-1","card");
        assertEquals("success",r.getStatus()); assertEquals("Card",payment.getPaymentMethod());
        assertEquals(money("20.00"),payment.getPlatformFee()); assertEquals(money("80.00"),payment.getInstructorEarning());
        verify(enrollments).save(any(Enrollment.class)); verify(earnings).save(any(InstructorEarning.class));
        assertEquals("success",service.confirmPayment("order-1").getStatus());
        verify(enrollments,times(1)).save(any(Enrollment.class));
    }
    @Test void expiredConfirmationRefundsWallet() {
        payment.setCreatedAt(LocalDateTime.now().minusHours(1)); payment.setWalletAmountUsed(money("15"));
        assertThrows(PaymentOrderExpiredException.class, () -> service.confirmPayment("order-1"));
        assertEquals("expired",payment.getStatus()); assertEquals(0,payment.getWalletAmountUsed().signum());
        verify(wallet).creditWallet(student,money("15"),"Refund for expired order order-1");
        verifyNoInteractions(enrollments);
    }
    @ParameterizedTest @ValueSource(strings={"failed","expired","disputed"})
    void rejectsNonConfirmableOrders(String status) {
        payment.setStatus(status); assertThrows(IllegalStateException.class, () -> service.confirmPayment("order-1"));
        verify(payments,never()).save(any());
    }
    @Test void cancelReleasesWalletOnlyOnce() {
        payment.setWalletAmountUsed(money("10"));
        assertEquals("failed",service.cancelPayment("order-1").getStatus());
        assertEquals("Checkout was cancelled.",payment.getFailureReason());
        service.cancelPayment("order-1");
        verify(wallet).creditWallet(student,money("10"),"Refund for failed order order-1");
        verifyNoInteractions(email,enrollments);
    }
    @Test void failureNotifiesStudentAndDoesNotEnroll() {
        assertEquals("failed",service.failPayment("order-1").getStatus());
        verify(email).sendPaymentFailedEmail(student.getEmail(),student.getName(),course.getTitle(),"order-1","Payment was not completed.");
        verifyNoInteractions(enrollments);
    }
    @Test void pollingExpiresOldOrdersAndReleasesWallet() {
        payment.setCreatedAt(LocalDateTime.now().minusHours(1)); payment.setWalletAmountUsed(money("12"));
        assertEquals("expired",service.getOrderStatus("order-1").get("status"));
        verify(wallet).creditWallet(student,money("12"),"Refund for expired order order-1");
        assertFalse(service.isOrderExpired(payment)); assertFalse(service.isOrderExpired(null));
    }
    @Test void missingOrdersRejected() {
        assertThrows(ResourceNotFoundException.class, () -> service.confirmPayment("missing"));
        assertThrows(ResourceNotFoundException.class, () -> service.failPayment("missing"));
        assertThrows(ResourceNotFoundException.class, () -> service.getOrderStatus("missing"));
    }
    @Test void ownershipEnforcedForAuthenticatedUser() {
        var other=new UsernamePasswordAuthenticationToken(user(4,"student"),null,List.of());
        SecurityContextHolder.getContext().setAuthentication(other);
        assertThrows(AccessDeniedException.class, () -> service.confirmPayment("order-1"));
        service.assertPaymentOwnership(new UsernamePasswordAuthenticationToken(student,null,List.of()),payment);
        service.assertPaymentOwnership(new UsernamePasswordAuthenticationToken(student.getEmail(),null,List.of()),payment);
        service.assertPaymentOwnership(new UsernamePasswordAuthenticationToken(admin,null,List.of()),payment);
    }
    @Test void transactionListsAreAuthorizedAndFiltered() {
        assertThrows(AccessDeniedException.class, () -> service.getStudentTransactions(null));
        assertThrows(AccessDeniedException.class, () -> service.getAllTransactions(student));
        when(payments.findByStudentIdOrderByCreatedAtDesc(1)).thenReturn(List.of(payment));
        assertTrue(service.getStudentTransactions(student).isEmpty());
        payment.setStatus("success"); assertEquals(1,service.getStudentTransactions(student).size());
        when(payments.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(payment));
        assertEquals(1,service.getAllTransactions(admin).size());
        assertThrows(AccessDeniedException.class, () -> service.transactionsPage(student,0,10));
        assertThrows(IllegalArgumentException.class, () -> service.transactionsPage(admin,-1,10));
        assertThrows(IllegalArgumentException.class, () -> service.transactionsPage(admin,0,201));
        when(payments.findAllByOrderByCreatedAtDescIdDesc(PageRequest.of(0,10))).thenReturn(new PageImpl<>(List.of(payment)));
        assertEquals(1L,service.transactionsPage(admin,0,10).get("totalElements"));
    }
    @Test void gatewayMissingReferenceRejected() {
        PaymentGateway gateway=mock(PaymentGateway.class); ReflectionTestUtils.setField(service,"gateway",gateway);
        assertThrows(IllegalStateException.class, () -> service.createPaymentOrder(student,request));
        when(gateway.createGatewayOrder(money("100.00"),"INR","course-8","Design")).thenReturn("provider-order");
        assertEquals("provider-order",service.createPaymentOrder(student,request).getOrderId());
    }
    @Test void normalizationAndCatalogFallback() {
        assertEquals("Saved Card",PaymentService.normalizePaymentMethod("saved_card"));
        assertEquals("Card",PaymentService.normalizePaymentMethod("credit card"));
        assertEquals("QR Payment",PaymentService.normalizePaymentMethod("QR"));
        assertEquals("UPI",PaymentService.normalizePaymentMethod("upi"));
        assertEquals("Net Banking",PaymentService.normalizePaymentMethod("net banking"));
        assertEquals("Wallet",PaymentService.normalizePaymentMethod("wallet"));
        assertEquals("Other",PaymentService.normalizePaymentMethod(" Other "));
        assertEquals("QR Payment",PaymentService.normalizePaymentMethod(null));
        course.setPrice(null);
        assertEquals(BigDecimal.ZERO, PaymentService.catalogPrice(course));
        // A negative price activates the catalog fallback; setPrice(null) stores zero.
        course.setPrice(money("-1"));
        course.setTitle("Machine learning"); assertEquals(money("899"),PaymentService.catalogPrice(course));
        course.setTitle("Java"); assertEquals(money("799"),PaymentService.catalogPrice(course));
        course.setTitle("Database"); assertEquals(money("699"),PaymentService.catalogPrice(course));
        course.setTitle("Design"); assertEquals(money("499"),PaymentService.catalogPrice(course));
        assertEquals(money("499"),PaymentService.catalogPrice(null));
    }
}
