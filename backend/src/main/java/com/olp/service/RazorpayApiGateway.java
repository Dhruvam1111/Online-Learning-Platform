package com.olp.service;

import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Razorpay REST adapter, enabled with payments.provider=razorpay.
 * Card, UPI and bank details are entered in Razorpay Checkout and never reach this server.
 */
@Component
@ConditionalOnProperty(name = "payments.provider", havingValue = "razorpay")
public class RazorpayApiGateway implements PaymentGateway {

    /** Authoritative payment state as reported by Razorpay. */
    public record ProviderPayment(String id, String orderId, long amountPaise, String currency, String status, String method) {}

    private static final Logger log = LoggerFactory.getLogger(RazorpayApiGateway.class);
    private static final String API = "https://api.razorpay.com/v1";

    @Autowired(required = false)
    private PaymentAuditService journal;
    private final RestTemplate client;
    private final String keyId;
    private final String keySecret;

    public RazorpayApiGateway(RestTemplateBuilder builder,
            @Value("${payments.razorpay.key-id:}") String keyId,
            @Value("${payments.razorpay.key-secret:}") String keySecret) {
        if (keyId == null || keyId.isBlank() || keySecret == null || keySecret.isBlank())
            throw new IllegalArgumentException(
                    "payments.provider=razorpay requires PAYMENTS_RAZORPAY_KEY_ID and PAYMENTS_RAZORPAY_KEY_SECRET.");
        this.keyId = keyId.trim();
        this.keySecret = keySecret.trim();
        this.client = builder
                .setConnectTimeout(Duration.ofSeconds(5))
                .setReadTimeout(Duration.ofSeconds(15))
                .basicAuthentication(this.keyId, this.keySecret)
                .build();
    }

    @Override
    public boolean isLive() {
        return true;
    }

    @Override
    public String getKeyId() {
        return keyId;
    }

    @Override
    public String createGatewayOrder(BigDecimal amount, String currency, String receipt, String courseTitle) {
        // A zero balance is settled entirely from the wallet or a coupon, so there is nothing to collect.
        if (amount.signum() == 0)
            return "OLP-" + java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        if (toPaise(amount) < 100)
            throw new IllegalArgumentException("Razorpay cannot collect less than ₹1.00. Adjust the coupon or wallet amount.");
        JsonNode order = call(HttpMethod.POST, "/orders", Map.of(
                "amount", toPaise(amount), "currency", currency, "receipt", receipt, "payment_capture", 1), null);
        return required(order, "id");
    }

    /** Checkout signs "orderId|paymentId" with the API key secret. */
    public boolean verifyCheckoutSignature(String orderId, String paymentId, String signature) {
        return orderId != null && paymentId != null
                && RazorpayWebhookSignature.matches(orderId + "|" + paymentId, signature, keySecret);
    }

    public ProviderPayment fetchPayment(String paymentId) {
        return payment(call(HttpMethod.GET, "/payments/" + providerId(paymentId), null, null));
    }

    public ProviderPayment capture(ProviderPayment authorized) {
        try {
            return payment(call(HttpMethod.POST, "/payments/" + providerId(authorized.id()) + "/capture",
                    Map.of("amount", authorized.amountPaise(), "currency", authorized.currency()), null));
        } catch (ResponseStatusException ex) {
            // Automatic capture may have won the race; Razorpay's current state decides.
            ProviderPayment current = fetchPayment(authorized.id());
            if ("captured".equals(current.status())) return current;
            throw ex;
        }
    }

    @Override
    public String executeRefund(String paymentId, BigDecimal amount, String reason) {
        return executeRefund(paymentId, amount, "INR", reason);
    }

    @Override
    public String executeRefund(String paymentId, BigDecimal amount, String currency, String reason) {
        return refund(paymentId, toPaise(amount), "refund-" + paymentId + "-" + toPaise(amount));
    }

    @Override
    public String reverseLateCapture(String orderId, BigDecimal amount, String currency) {
        for (JsonNode item : call(HttpMethod.GET, "/orders/" + providerId(orderId) + "/payments", null, null).path("items")) {
            if ("captured".equals(item.path("status").asText()))
                return refund(item.path("id").asText(), item.path("amount").asLong(), "late-" + orderId);
        }
        throw new IllegalStateException("Razorpay has no captured payment to reverse for this order.");
    }

    @Override
    public String createMethodToken(String method) {
        throw simulatorOnly("Saved payment methods");
    }

    @Override
    public String linkBankAccount(com.olp.dto.BankPayoutRequest bank, String holderName) {
        throw simulatorOnly("Linking payout accounts");
    }

    @Override
    public String transferPayout(String token, BigDecimal amount, String currency, String idempotencyKey) {
        throw simulatorOnly("Instructor payouts");
    }

    @Override
    public List<Map<String, Object>> captureReports() {
        return journal == null ? List.of() : journal.list("gateway.capture");
    }

    @Override
    public List<Map<String, Object>> refundReports() {
        return journal == null ? List.of() : journal.list("gateway.refund");
    }

    static long toPaise(BigDecimal amount) {
        return amount.movePointRight(2).longValueExact();
    }

    /** The idempotency key makes a retry after a timeout or rollback return the original refund. */
    private String refund(String paymentId, long paise, String idempotencyKey) {
        JsonNode refund = call(HttpMethod.POST, "/payments/" + providerId(paymentId) + "/refund",
                Map.of("amount", paise), idempotencyKey);
        if ("failed".equals(refund.path("status").asText()))
            throw new IllegalStateException("Razorpay could not process this refund. Check the Razorpay dashboard.");
        return required(refund, "id");
    }

    private JsonNode call(HttpMethod method, String path, Object body, String idempotencyKey) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (idempotencyKey != null) headers.set("X-Refund-Idempotency", idempotencyKey);
        try {
            JsonNode response = client.exchange(API + path, method, new HttpEntity<>(body, headers), JsonNode.class).getBody();
            if (response != null) return response;
        } catch (RestClientResponseException ex) {
            log.error("[Razorpay] {} {} failed with HTTP {}: {}", method, path, ex.getStatusCode().value(), ex.getResponseBodyAsString());
        } catch (RestClientException ex) {
            log.error("[Razorpay] {} {} did not complete: {}", method, path, ex.getMessage());
        }
        throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "The payment provider could not complete this request. Please try again.");
    }

    private static ProviderPayment payment(JsonNode node) {
        return new ProviderPayment(required(node, "id"), node.path("order_id").asText(""), node.path("amount").asLong(-1),
                node.path("currency").asText(""), node.path("status").asText(""), node.path("method").asText(""));
    }

    private static String required(JsonNode node, String field) {
        String value = node.path(field).asText("");
        if (value.isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "The payment provider returned an incomplete response.");
        return value;
    }

    /** IDs become URL path segments, so only Razorpay's own alphabet is accepted. */
    private static String providerId(String id) {
        if (id == null || !id.matches("[A-Za-z0-9_]{1,60}")) throw new IllegalArgumentException("Invalid payment reference.");
        return id;
    }

    private static IllegalStateException simulatorOnly(String feature) {
        return new IllegalStateException(feature + " are only available in the payment simulator.");
    }
}
