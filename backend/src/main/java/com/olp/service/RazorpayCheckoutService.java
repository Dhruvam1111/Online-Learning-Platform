package com.olp.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.olp.dto.PaymentTransactionResponse;
import com.olp.entity.Payment;
import com.olp.entity.WebhookEvent;
import com.olp.exception.PaymentOrderExpiredException;
import com.olp.exception.ResourceNotFoundException;
import com.olp.repository.PaymentRepository;
import com.olp.repository.WebhookEventRepository;
import com.olp.service.RazorpayApiGateway.ProviderPayment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Settles Razorpay orders. The browser callback and the webhook share one path, and enrollment
 * is granted only after Razorpay itself reports a matching captured payment.
 */
@Service
@ConditionalOnProperty(name = "payments.provider", havingValue = "razorpay")
public class RazorpayCheckoutService {
    private static final Logger log = LoggerFactory.getLogger(RazorpayCheckoutService.class);

    private record Outcome(PaymentTransactionResponse payment, boolean orderClosed) {}

    private final RazorpayApiGateway gateway;
    private final PaymentWebhookAuthenticator signatures;
    private final PaymentService checkout;
    private final PaymentEventActions actions;
    private final PaymentRepository payments;
    private final WebhookEventRepository events;
    private final TransactionTemplate transaction;
    private final ObjectMapper json = new ObjectMapper();
    @Autowired(required = false)
    private InstructorPayoutHistoryService payoutHistory;

    public RazorpayCheckoutService(RazorpayApiGateway gateway, PaymentWebhookAuthenticator signatures,
            PaymentService checkout, PaymentEventActions actions, PaymentRepository payments,
            WebhookEventRepository events, PlatformTransactionManager transactions) {
        this.gateway = gateway;
        this.signatures = signatures;
        this.checkout = checkout;
        this.actions = actions;
        this.payments = payments;
        this.events = events;
        this.transaction = new TransactionTemplate(transactions);
    }

    public PaymentTransactionResponse verify(String orderId, String paymentId, String signature) {
        if (!gateway.verifyCheckoutSignature(orderId, paymentId, signature))
            throw new IllegalArgumentException("The payment signature could not be verified.");
        Outcome outcome = settle(orderId, gateway.fetchPayment(paymentId));
        // Thrown after commit so the reversal of a late capture is kept.
        if (outcome.orderClosed())
            throw new PaymentOrderExpiredException("This order closed before the payment completed. Your payment is being returned to its source.");
        if (outcome.payment() == null)
            throw new IllegalStateException("This order cannot be confirmed.");
        return outcome.payment();
    }

    /** Returns false for unauthenticated or malformed calls; other failures propagate so Razorpay retries. */
    public boolean processWebhook(String rawPayload, String signature, String eventId) {
        if (!signatures.verify(rawPayload, signature)) return false;
        JsonNode event;
        try {
            event = json.readTree(rawPayload);
        } catch (JsonProcessingException ex) {
            return false;
        }
        String type = event.path("event").asText("");
        if (type.isBlank() || type.length() > 50) return false;
        String id = eventId != null && eventId.matches("[A-Za-z0-9_-]{1,100}") ? eventId
                : "rzp_" + UUID.nameUUIDFromBytes(rawPayload.getBytes(StandardCharsets.UTF_8));
        if (events.existsByEventId(id)) return true;

        JsonNode payment = event.at("/payload/payment/entity");
        String orderId = payment.path("order_id").asText("");
        String paymentId = payment.path("id").asText("");
        switch (type) {
            case "payment.captured", "order.paid" -> {
                if (!orderId.isBlank() && payments.findByOrderId(orderId).isPresent())
                    settle(orderId, gateway.fetchPayment(paymentId));
                else
                    log.warn("[Razorpay] Ignoring {} for an order this platform did not create.", type);
            }
            case "payment.dispute.created", "payment.dispute.won", "payment.dispute.lost" -> {
                String disputed = event.at("/payload/dispute/entity/payment_id").asText(paymentId);
                dispute(disputed, type.substring("payment.dispute.".length()), id);
            }
            case "refund.failed" -> log.error("[Razorpay] Refund {} failed after it was accepted; review it in the Razorpay dashboard.",
                    event.at("/payload/refund/entity/id").asText(""));
            // payment.failed is one attempt; the customer can still retry the same order.
            default -> log.info("[Razorpay] No action needed for {}.", type);
        }
        // Store references only; provider payloads carry customer contact details.
        events.save(new WebhookEvent(id, type, json.valueToTree(Map.of("orderId", orderId, "paymentId", paymentId)).toString()));
        return true;
    }

    private Outcome settle(String orderId, ProviderPayment reported) {
        return transaction.execute(status -> {
            Payment order = payments.findByOrderIdForUpdate(orderId)
                    .orElseThrow(() -> new ResourceNotFoundException("Payment order not found: " + orderId));
            if (!orderId.equals(reported.orderId()) || !"INR".equals(reported.currency())
                    || reported.amountPaise() != RazorpayApiGateway.toPaise(order.getAmount()))
                throw new IllegalStateException("The Razorpay payment does not match this order.");

            // Applies the order timeout and releases reserved wallet funds when it has passed.
            String state = String.valueOf(checkout.getOrderStatus(orderId).get("status"));
            if ("created".equals(state)) {
                ProviderPayment captured = "authorized".equals(reported.status()) ? gateway.capture(reported) : reported;
                if (!"captured".equals(captured.status()))
                    throw new IllegalStateException("Razorpay has not captured this payment.");
                return new Outcome(checkout.confirmVerifiedPayment(orderId, captured.id(), captured.method()), false);
            }
            if (Set.of("expired", "failed", "cancelled").contains(state)) {
                // An authorized but uncaptured payment is returned by Razorpay without a refund.
                if ("captured".equals(reported.status())) {
                    order.setPaymentId(reported.id());
                    actions.reverseLateCapture(order);
                }
                return new Outcome(null, true);
            }
            return new Outcome("success".equals(state)
                    ? checkout.confirmVerifiedPayment(orderId, reported.id(), reported.method()) : null, false);
        });
    }

    private void dispute(String paymentId, String outcome, String eventId) {
        transaction.executeWithoutResult(status -> payments.findByPaymentIdForUpdate(paymentId).ifPresent(payment -> {
            boolean opened = "created".equals(outcome);
            actions.dispute(payment, opened ? "chargeback.opened" : "chargeback.resolved", opened ? "" : outcome);
            if (payoutHistory != null)
                payoutHistory.applyDisputeState(payment, opened, opened ? "" : outcome, eventId, "Razorpay dispute " + outcome);
        }));
    }
}
