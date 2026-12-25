package com.olp.service;

import com.olp.dto.PaymentTransactionResponse;
import com.olp.entity.*;
import com.olp.exception.PaymentOrderExpiredException;
import com.olp.repository.*;
import com.olp.service.RazorpayApiGateway.ProviderPayment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;

import java.math.BigDecimal;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RazorpayCheckoutServiceTest {
    private static final String HOOK = "unit-test-hook";
    @Mock RazorpayApiGateway gateway;
    @Mock PaymentService checkout;
    @Mock PaymentEventActions actions;
    @Mock PaymentRepository payments;
    @Mock WebhookEventRepository events;
    @Mock PlatformTransactionManager transactions;
    private RazorpayCheckoutService service;
    private Payment order;
    private final PaymentTransactionResponse receipt = mock(PaymentTransactionResponse.class);

    @BeforeEach
    void setUp() {
        service = new RazorpayCheckoutService(gateway, new RazorpayWebhookSignature(HOOK), checkout, actions, payments, events, transactions);
        order = new Payment("order_1", new User(), new Course(), new BigDecimal("499.00"), "INR");
        when(payments.findByOrderIdForUpdate("order_1")).thenReturn(Optional.of(order));
        when(payments.findByOrderId("order_1")).thenReturn(Optional.of(order));
        when(gateway.verifyCheckoutSignature("order_1", "pay_1", "good")).thenReturn(true);
        when(checkout.confirmVerifiedPayment("order_1", "pay_1", "upi")).thenReturn(receipt);
        orderIs("created");
        provider("order_1", 49900, "INR", "captured");
    }

    private void orderIs(String status) {
        when(checkout.getOrderStatus("order_1")).thenReturn(Map.of("status", status));
    }

    private void provider(String orderId, long paise, String currency, String status) {
        when(gateway.fetchPayment("pay_1")).thenReturn(new ProviderPayment("pay_1", orderId, paise, currency, status, "upi"));
    }

    private void neverEnrolls() {
        verify(checkout, never()).confirmVerifiedPayment(any(), any(), any());
    }

    @Test
    void capturedMatchingPaymentIsConfirmed() {
        assertSame(receipt, service.verify("order_1", "pay_1", "good"));
    }

    @Test
    void forgedSignatureNeverReachesTheProvider() {
        assertThrows(IllegalArgumentException.class, () -> service.verify("order_1", "pay_1", "sig_ok"));
        verify(gateway, never()).fetchPayment(any());
        neverEnrolls();
    }

    @Test
    void mismatchedOrderAmountOrCurrencyIsRejected() {
        provider("order_2", 49900, "INR", "captured");
        assertThrows(IllegalStateException.class, () -> service.verify("order_1", "pay_1", "good"));
        provider("order_1", 100, "INR", "captured");
        assertThrows(IllegalStateException.class, () -> service.verify("order_1", "pay_1", "good"));
        provider("order_1", 49900, "USD", "captured");
        assertThrows(IllegalStateException.class, () -> service.verify("order_1", "pay_1", "good"));
        neverEnrolls();
    }

    @Test
    void uncapturedPaymentIsRejectedAndAuthorizedPaymentIsCaptured() {
        provider("order_1", 49900, "INR", "failed");
        assertThrows(IllegalStateException.class, () -> service.verify("order_1", "pay_1", "good"));
        neverEnrolls();
        provider("order_1", 49900, "INR", "authorized");
        when(gateway.capture(any())).thenReturn(new ProviderPayment("pay_1", "order_1", 49900, "INR", "captured", "upi"));
        assertSame(receipt, service.verify("order_1", "pay_1", "good"));
    }

    @Test
    void latePaymentIsReversedAndCommittedWithoutEnrollment() {
        orderIs("expired");
        assertThrows(PaymentOrderExpiredException.class, () -> service.verify("order_1", "pay_1", "good"));
        verify(actions).reverseLateCapture(order);
        verify(transactions).commit(any());
        verify(transactions, never()).rollback(any());
        neverEnrolls();
    }

    private static String event(String type) {
        return "{\"event\":\"" + type + "\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"pay_1\",\"order_id\":\"order_1\",\"email\":\"private@example.com\"}},"
                + "\"dispute\":{\"entity\":{\"payment_id\":\"pay_1\"}}}}";
    }

    private static String sign(String body) {
        return HexFormat.of().formatHex(RazorpayWebhookSignature.hmac(body, HOOK));
    }

    @Test
    void signedCaptureWebhookSettlesOnceAndStoresNoContactDetails() {
        String body = event("payment.captured");
        assertTrue(service.processWebhook(body, sign(body), "evt_1"));
        verify(checkout).confirmVerifiedPayment("order_1", "pay_1", "upi");
        var saved = ArgumentCaptor.forClass(WebhookEvent.class);
        verify(events).save(saved.capture());
        assertEquals("evt_1", saved.getValue().getEventId());
        assertFalse(saved.getValue().getPayload().contains("private@example.com"));

        when(events.existsByEventId("evt_1")).thenReturn(true);
        assertTrue(service.processWebhook(body, sign(body), "evt_1"));
        verify(checkout, times(1)).confirmVerifiedPayment(any(), any(), any());
    }

    @Test
    void unsignedOrTamperedWebhookIsRejected() {
        String body = event("payment.captured");
        assertFalse(service.processWebhook(body, null, "evt_1"));
        assertFalse(service.processWebhook(body + " ", sign(body), "evt_1"));
        verifyNoInteractions(events);
        neverEnrolls();
    }

    @Test
    void failedAttemptLeavesOrderPayableAndUnknownOrdersAreIgnored() {
        String failed = event("payment.failed");
        assertTrue(service.processWebhook(failed, sign(failed), "evt_2"));
        verify(checkout, never()).failPayment(any());
        when(payments.findByOrderId("order_1")).thenReturn(Optional.empty());
        String foreign = event("payment.captured");
        assertTrue(service.processWebhook(foreign, sign(foreign), "evt_3"));
        neverEnrolls();
    }

    @Test
    void settlementFailureIsNotRecordedSoRazorpayRetries() {
        when(gateway.fetchPayment("pay_1")).thenThrow(new IllegalStateException("down"));
        String body = event("payment.captured");
        assertThrows(IllegalStateException.class, () -> service.processWebhook(body, sign(body), "evt_4"));
        verify(events, never()).save(any());
    }

    @Test
    void disputesHoldAndResolveThePurchase() {
        when(payments.findByPaymentIdForUpdate("pay_1")).thenReturn(Optional.of(order));
        String opened = event("payment.dispute.created"), lost = event("payment.dispute.lost");
        service.processWebhook(opened, sign(opened), "evt_5");
        service.processWebhook(lost, sign(lost), "evt_6");
        verify(actions).dispute(order, "chargeback.opened", "");
        verify(actions).dispute(order, "chargeback.resolved", "lost");
    }

    /** Every simulated confirmation route ends in PaymentService.confirmPayment. */
    @Test
    void simulatorShortcutsAreClosedWhenLive() {
        when(gateway.isLive()).thenReturn(true);
        var payment = new PaymentService(payments, null, null, null, null, null, null, null);
        ReflectionTestUtils.setField(payment, "gateway", gateway);
        assertThrows(IllegalStateException.class, () -> payment.confirmPayment("order_1"));
        assertThrows(IllegalStateException.class, () -> payment.confirmPayment("order_1", "Card"));
        assertThrows(IllegalStateException.class, () -> payment.simulatePaymentSuccess("order_1"));

        var student = new User("A", "a@example.com", "h", "student", "active");
        var wallet = new WalletService(null, null);
        ReflectionTestUtils.setField(wallet, "gateway", gateway);
        assertThrows(IllegalStateException.class, () -> wallet.topUp(student, BigDecimal.TEN, "r1", "success"));
        var qr = new UpiQrCodeService(payments);
        ReflectionTestUtils.setField(qr, "gateway", gateway);
        assertThrows(IllegalStateException.class, () -> qr.generateUpiQr("order_1"));
    }
}
