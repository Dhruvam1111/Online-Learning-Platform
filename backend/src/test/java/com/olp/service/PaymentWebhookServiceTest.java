package com.olp.service;

import com.olp.entity.Payment;
import com.olp.entity.WebhookEvent;
import com.olp.repository.PaymentRepository;
import com.olp.repository.WebhookEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import java.util.Map;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentWebhookServiceTest {
    private final PaymentRepository payments = mock(PaymentRepository.class);
    private final WebhookEventRepository events = mock(WebhookEventRepository.class);
    private final PaymentService settlement = mock(PaymentService.class);
    private final PaymentEventActions actions = mock(PaymentEventActions.class);
    private final PaymentWebhookAuthenticator signatures = mock(PaymentWebhookAuthenticator.class);
    private final InstructorPayoutHistoryService history = mock(InstructorPayoutHistoryService.class);
    private final Payment payment = new Payment();
    private final PaymentWebhookService service = new PaymentWebhookService(payments, events, settlement, actions, signatures);

    @BeforeEach void setup() {
        org.springframework.test.util.ReflectionTestUtils.setField(service, "payoutHistoryService", history);
        when(signatures.verify(anyString(), eq("sig"))).thenReturn(true);
        when(payments.findByOrderIdForUpdate("OLP-123")).thenReturn(Optional.of(payment));
    }
    private String event(String type, String extra) {
        return "{\"event\":\"" + type + "\",\"event_id\":\"e1\",\"order_id\":\"OLP-123\"" + extra + "}";
    }
    @Test void rejectsInvalidSignature() {
        assertFalse(service.processWebhook(event("payment.pending", ""), "bad"));
        verifyNoInteractions(payments, events, actions, settlement, history);
    }
    @ParameterizedTest
    @ValueSource(strings={"{", "null", "[]", "{}", "{\"event\":\"payment.pending\",\"event_id\":\"!\",\"order_id\":\"OLP-123\"}", "{\"event\":\"payment.pending\",\"event_id\":\"e1\",\"order_id\":\"bad\"}", "{\"unknown\":1}"})
    void rejectsInvalidPayload(String raw) {
        assertFalse(service.processWebhook(raw, "sig"));
        verifyNoInteractions(payments, events, actions, settlement, history);
    }
    @Test void duplicateEventsMustMatchOriginalPayload() {
        String raw = event("payment.pending", "");
        when(events.findByEventId("e1")).thenReturn(Optional.of(new WebhookEvent("e1", "payment.pending", raw)));
        assertTrue(service.processWebhook(raw, "sig"));
        assertFalse(service.processWebhook(event("payment.failed", ""), "sig"));
        verify(events, never()).save(any());
        verifyNoInteractions(settlement, actions, history);
    }
    @Test void unknownOrderRejected() {
        when(payments.findByOrderIdForUpdate("OLP-123")).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.processWebhook(event("payment.failed", ""), "sig"));
        verify(events, never()).save(any());
    }
    @ParameterizedTest
    @ValueSource(strings={"created", "expired", "failed", "cancelled", "success"})
    void confirmedPaymentRespectsCurrentState(String state) {
        when(settlement.getOrderStatus("OLP-123")).thenReturn(Map.of("status", state));
        assertTrue(service.processWebhook(event("payment.confirmed", ""), "sig"));
        verify(settlement, times(state.equals("created") ? 1 : 0)).confirmPayment("OLP-123");
        verify(actions, times(java.util.Set.of("expired", "failed", "cancelled").contains(state) ? 1 : 0)).reverseLateCapture(payment);
        verify(events).save(any(WebhookEvent.class));
    }
    @Test void failedPaymentDelegatesAndRecordsEvent() {
        String raw = event("payment.failed", "");
        assertTrue(service.processWebhook(raw, "sig"));
        verify(settlement).failPayment("OLP-123");
        ArgumentCaptor<WebhookEvent> captor = ArgumentCaptor.forClass(WebhookEvent.class);
        verify(events).save(captor.capture());
        assertEquals(raw, captor.getValue().getPayload());
        assertEquals("e1", captor.getValue().getEventId());
    }
    @Test void pendingPaymentDoesNotChangeState() {
        assertTrue(service.processWebhook(event("payment.pending", ""), "sig"));
        verifyNoInteractions(settlement, actions, history);
        verify(events).save(any(WebhookEvent.class));
    }
    @ParameterizedTest @ValueSource(strings={"pending","processed","failed"})
    void refundEventsDelegate(String state) {
        assertTrue(service.processWebhook(event("refund." + state, ",\"refund_id\":\"r1\""), "sig"));
        verify(actions).refund(payment, "r1", state);
    }
    @Test void missingRefundIdRejected() {
        assertThrows(IllegalArgumentException.class, () -> service.processWebhook(event("refund.processed", ""), "sig"));
        verify(events, never()).save(any());
    }
    @ParameterizedTest @ValueSource(strings={"pending","processing","successful","failed","delayed"})
    void payoutEventsMapState(String state) {
        String type = "payout." + state;
        assertTrue(service.processWebhook(event(type, ",\"earning_id\":7,\"gateway_reference\":\"ref1\",\"reason\":\"test\""), "sig"));
        verify(actions).payout(payment, 7, state.equals("successful") ? "paid" : state.equals("pending") ? "processing" : state);
        verify(history).syncPayoutWebhookForEarning(payment, 7, "ref1", type, "e1", "test");
    }
    @Test void missingEarningIdRejected() {
        assertThrows(IllegalArgumentException.class, () -> service.processWebhook(event("payout.successful", ""), "sig"));
        verify(events, never()).save(any());
    }
    @Test void referenceOnlyPayoutIsIdempotent() {
        String raw = "{\"event\":\"payout.successful\",\"event_id\":\"e1\",\"payout_reference\":\"ref-1\"}";
        assertTrue(service.processWebhook(raw,"sig"));
        when(events.findByEventId("e1")).thenReturn(Optional.of(new WebhookEvent("e1","payout.successful",raw)));
        assertTrue(service.processWebhook(raw,"sig"));
        assertFalse(service.processWebhook(raw.replace("ref-1", "ref-2"),"sig"));
        assertFalse(service.processWebhook(raw.replace("ref-1", "bad ref"),"sig"));
        verify(history).applyPayoutWebhookByReference("ref-1","payout.successful","e1", "");
        verifyNoInteractions(payments);
        verify(events).save(any(WebhookEvent.class));
    }
    @ParameterizedTest @ValueSource(strings={"opened","resolved"})
    void chargebackDelegates(String state) {
        String type="chargeback."+state;
        assertTrue(service.processWebhook(event(type, ",\"outcome\":\"lost\""),"sig"));
        verify(actions).dispute(payment,type,"lost");
        verify(history).applyDisputeState(payment,state.equals("opened"),"lost","e1", "");
    }
}
