package com.olp.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.client.MockServerRestTemplateCustomizer;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class RazorpayApiGatewayTest {
    private static final String API = "https://api.razorpay.com/v1";
    private static final String SECRET = "unit-test-value";
    private RazorpayApiGateway gateway;
    private MockRestServiceServer server;

    @BeforeEach
    void setUp() {
        var customizer = new MockServerRestTemplateCustomizer();
        gateway = new RazorpayApiGateway(new RestTemplateBuilder(customizer), "rzp_test_unit", SECRET);
        server = customizer.getServer();
    }

    @Test
    void createsOrderInPaiseWithAuthentication() {
        server.expect(requestTo(API + "/orders")).andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", org.hamcrest.Matchers.startsWith("Basic ")))
                .andExpect(jsonPath("$.amount").value(49950)).andExpect(jsonPath("$.currency").value("INR"))
                .andRespond(withSuccess("{\"id\":\"order_1\"}", MediaType.APPLICATION_JSON));
        assertEquals("order_1", gateway.createGatewayOrder(new BigDecimal("499.50"), "INR", "course-1", "Java"));
        server.verify();
    }

    @Test
    void zeroAmountNeedsNoProviderOrderAndTinyAmountIsRejected() {
        assertTrue(gateway.createGatewayOrder(new BigDecimal("0.00"), "INR", "r", "c").startsWith("OLP-"));
        assertThrows(IllegalArgumentException.class,
                () -> gateway.createGatewayOrder(new BigDecimal("0.99"), "INR", "r", "c"));
        server.verify();
    }

    @Test
    void checkoutSignatureCoversOrderPaymentAndKey() {
        String valid = HexFormat.of().formatHex(RazorpayWebhookSignature.hmac("order_1|pay_1", SECRET));
        assertTrue(gateway.verifyCheckoutSignature("order_1", "pay_1", valid));
        assertFalse(gateway.verifyCheckoutSignature("order_1", "pay_2", valid));
        assertFalse(gateway.verifyCheckoutSignature("order_2", "pay_1", valid));
        assertFalse(gateway.verifyCheckoutSignature("order_1", "pay_1", "sig_ok"));
        assertFalse(gateway.verifyCheckoutSignature("order_1", "pay_1", null));
    }

    @Test
    void refundSendsIdempotencyKey() {
        server.expect(requestTo(API + "/payments/pay_1/refund"))
                .andExpect(header("X-Refund-Idempotency", "refund-pay_1-10000"))
                .andExpect(jsonPath("$.amount").value(10000))
                .andRespond(withSuccess("{\"id\":\"rfnd_1\",\"status\":\"pending\"}", MediaType.APPLICATION_JSON));
        assertEquals("rfnd_1", gateway.executeRefund("pay_1", new BigDecimal("100.00"), "INR", "reason"));
        server.verify();
    }

    @Test
    void failedRefundIsNotReportedAsSuccess() {
        server.expect(requestTo(API + "/payments/pay_1/refund"))
                .andRespond(withSuccess("{\"id\":\"rfnd_1\",\"status\":\"failed\"}", MediaType.APPLICATION_JSON));
        assertThrows(IllegalStateException.class, () -> gateway.executeRefund("pay_1", BigDecimal.TEN, "reason"));
    }

    @Test
    void lateCaptureRefundsOnlyTheCapturedAttempt() {
        server.expect(requestTo(API + "/orders/order_1/payments")).andRespond(withSuccess(
                "{\"items\":[{\"id\":\"pay_bad\",\"status\":\"failed\",\"amount\":100},{\"id\":\"pay_ok\",\"status\":\"captured\",\"amount\":100}]}",
                MediaType.APPLICATION_JSON));
        server.expect(requestTo(API + "/payments/pay_ok/refund"))
                .andRespond(withSuccess("{\"id\":\"rfnd_2\",\"status\":\"processed\"}", MediaType.APPLICATION_JSON));
        assertEquals("rfnd_2", gateway.reverseLateCapture("order_1", BigDecimal.ONE, "INR"));
        server.verify();
    }

    @Test
    void captureRaceUsesCurrentProviderState() {
        String body = "{\"id\":\"pay_1\",\"order_id\":\"order_1\",\"amount\":100,\"currency\":\"INR\",\"status\":\"captured\",\"method\":\"upi\"}";
        server.expect(requestTo(API + "/payments/pay_1/capture")).andRespond(withBadRequest());
        server.expect(requestTo(API + "/payments/pay_1")).andRespond(withSuccess(body, MediaType.APPLICATION_JSON));
        var authorized = new RazorpayApiGateway.ProviderPayment("pay_1", "order_1", 100, "INR", "authorized", "upi");
        assertEquals("captured", gateway.capture(authorized).status());
    }

    @Test
    void providerFailureIsABadGatewayAndIdsCannotAlterThePath() {
        server.expect(requestTo(API + "/payments/pay_1")).andRespond(withServerError());
        var error = assertThrows(ResponseStatusException.class, () -> gateway.fetchPayment("pay_1"));
        assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());
        assertThrows(IllegalArgumentException.class, () -> gateway.fetchPayment("../orders"));
    }

    @Test
    void simulatedMoneyMovementAndMissingKeysAreRefused() {
        assertTrue(gateway.isLive());
        assertThrows(IllegalStateException.class, () -> gateway.createMethodToken("card"));
        assertThrows(IllegalStateException.class, () -> gateway.linkBankAccount(null, "x"));
        assertThrows(IllegalStateException.class, () -> gateway.transferPayout("sim_bank_1", BigDecimal.ONE, "INR", "k"));
        assertThrows(IllegalArgumentException.class, () -> new RazorpayApiGateway(new RestTemplateBuilder(), "", ""));
        assertThrows(IllegalArgumentException.class, () -> new RazorpayWebhookSignature(" "));
        assertThrows(IllegalStateException.class, () -> new RazorpayWebhookSignature("hook").sign("{}"));
    }
}
