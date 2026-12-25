package com.olp.service;

import com.olp.dto.CreatePaymentOrderRequest;
import com.olp.dto.PaymentOrderResponse;
import com.olp.dto.RefundRequest;
import com.olp.entity.*;
import com.olp.exception.PaymentOrderExpiredException;
import com.olp.repository.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.MockServerRestTemplateCustomizer;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.client.MockRestServiceServer;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** Live-mode wiring and settlement against a disposable database and a stubbed Razorpay API. */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {PaymentConcurrencyIntegrationTest.TestConfig.class, RazorpaySettlementIntegrationTest.LiveConfig.class})
@TestPropertySource(properties = "payments.provider=razorpay")
class RazorpaySettlementIntegrationTest {
    private static final String API = "https://api.razorpay.com/v1";

    @Configuration
    @Import(RazorpayCheckoutService.class)
    static class LiveConfig {
        @Bean MockServerRestTemplateCustomizer customizer() { return new MockServerRestTemplateCustomizer(); }
        // The shared configuration registers the simulator directly, so the live beans take precedence here.
        @Bean @Primary RazorpayApiGateway liveGateway(MockServerRestTemplateCustomizer customizer) {
            return new RazorpayApiGateway(new RestTemplateBuilder(customizer), "rzp_test_unit", "unit-key");
        }
        @Bean @Primary RazorpayWebhookSignature liveSignatures() { return new RazorpayWebhookSignature("unit-hook"); }
        @Bean @Primary RefundService liveRefunds(PaymentRepository payments, RefundRepository refunds, EnrollmentRepository enrollments,
                RazorpayApiGateway gateway, EmailService email, WalletService wallets) {
            return new RefundService(payments, refunds, enrollments, gateway, email, wallets);
        }
    }

    @Autowired MockServerRestTemplateCustomizer customizer;
    @Autowired RazorpayCheckoutService razorpay;
    @Autowired PaymentService payments;
    @Autowired RefundService refunds;
    @Autowired WalletService wallets;
    @Autowired UserRepository users;
    @Autowired CourseRepository courses;
    @Autowired PaymentRepository paymentRows;
    @Autowired EnrollmentRepository enrollments;
    @Autowired InstructorEarningRepository earnings;
    @Autowired RefundRepository refundRows;
    @Autowired WalletRepository walletRows;
    @Autowired WalletTransactionRepository walletTransactions;
    @Autowired WebhookEventRepository events;
    @Autowired JdbcTemplate jdbc;
    private MockRestServiceServer server;
    private User student;
    private Course course;

    @AfterEach
    void clear() {
        refundRows.deleteAll(); earnings.deleteAll(); enrollments.deleteAll();
        paymentRows.deleteAll(); walletTransactions.deleteAll(); walletRows.deleteAll();
        courses.deleteAll(); users.deleteAll(); events.deleteAll();
    }

    @BeforeEach
    void setUp() {
        clear();
        server = customizer.getServer();
        server.reset();
        student = users.save(new User("Live Student", "live@student.invalid", "hash", "student", "active"));
        User instructor = users.save(new User("Live Instructor", "live@instructor.invalid", "hash", "instructor", "active"));
        course = new Course(instructor, "Live Course", "Settlement", CourseStatus.PUBLISHED);
        course.setPrice(new BigDecimal("500.00"));
        course = courses.save(course);
    }

    private void stub(String path, String body) {
        server.expect(requestTo(API + path)).andRespond(withSuccess(body, MediaType.APPLICATION_JSON));
    }

    private static String payment(long paise) {
        return "{\"id\":\"pay_1\",\"order_id\":\"order_1\",\"amount\":" + paise + ",\"currency\":\"INR\",\"status\":\"captured\",\"method\":\"upi\"}";
    }

    private static String signature() {
        return HexFormat.of().formatHex(RazorpayWebhookSignature.hmac("order_1|pay_1", "unit-key"));
    }

    private PaymentOrderResponse order(String wallet) {
        wallets.creditWallet(student, new BigDecimal(wallet), "Fixture");
        var request = new CreatePaymentOrderRequest(course.getId(), new BigDecimal("500.00"), "INR");
        request.setUseWallet(true);
        return payments.createPaymentOrder(student, request);
    }

    private void balance(String expected) {
        assertEquals(0, new BigDecimal(expected).compareTo(wallets.getBalance(student)));
    }

    @Test
    void paidOrderEnrollsOnceAndRefundsThroughRazorpay() {
        stub("/orders", "{\"id\":\"order_1\"}");
        stub("/payments/pay_1", payment(30000));
        stub("/payments/pay_1", payment(30000));
        stub("/payments/pay_1/refund", "{\"id\":\"rfnd_1\",\"status\":\"processed\"}");
        var order = order("200");
        assertEquals("razorpay", order.getProvider());
        assertEquals("rzp_test_unit", order.getKeyId());
        assertEquals(30000, order.getAmountInPaise());
        assertThrows(IllegalStateException.class, () -> payments.confirmPayment("order_1"));
        assertEquals(0, enrollments.count());

        assertEquals("pay_1", razorpay.verify("order_1", "pay_1", signature()).getPaymentId());
        String event = "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"pay_1\",\"order_id\":\"order_1\"}}}}";
        assertTrue(razorpay.processWebhook(event, HexFormat.of().formatHex(RazorpayWebhookSignature.hmac(event, "unit-hook")), "evt_1"));
        assertEquals(1, enrollments.count());
        assertEquals(1, earnings.count());
        assertThrows(IllegalStateException.class, () -> order("0"));

        assertEquals("rfnd_1", refunds.processRefund(student, new RefundRequest("order_1", null, "Changed my mind")).getRefundId());
        assertEquals(0, enrollments.count());
        balance("200");
        server.verify();
    }

    @Test
    void paymentAfterExpiryIsReturnedWithoutEnrollment() {
        stub("/orders", "{\"id\":\"order_1\"}");
        stub("/payments/pay_1", payment(30000));
        stub("/orders/order_1/payments", "{\"items\":[" + payment(30000) + "]}");
        stub("/payments/pay_1/refund", "{\"id\":\"rfnd_late\",\"status\":\"processed\"}");
        order("200");
        jdbc.update("UPDATE payments SET created_at = ? WHERE order_id = 'order_1'", LocalDateTime.now().minusMinutes(25));

        assertThrows(PaymentOrderExpiredException.class, () -> razorpay.verify("order_1", "pay_1", signature()));
        assertEquals(0, enrollments.count());
        assertEquals("rfnd_late", refundRows.findAll().get(0).getRazorpayRefundId());
        assertEquals("expired", paymentRows.findByOrderId("order_1").orElseThrow().getStatus());
        balance("200");
        server.verify();
    }

    @Test
    void underpaymentIsRejected() {
        stub("/orders", "{\"id\":\"order_1\"}");
        stub("/payments/pay_1", payment(100));
        order("0");
        assertThrows(IllegalStateException.class, () -> razorpay.verify("order_1", "pay_1", signature()));
        assertEquals(0, enrollments.count());
        assertEquals("created", paymentRows.findByOrderId("order_1").orElseThrow().getStatus());
    }
}
