package com.olp.service;

import org.junit.jupiter.api.Test;
import java.time.Instant;
import static org.junit.jupiter.api.Assertions.*;

class PaymentWebhookSignatureCoverageTest {
    private static final String SECRET = "0123456789abcdef0123456789abcdef";
    @Test void signsAndVerifiesExactPayloadAcrossInstances() {
        var signer = new PaymentWebhookSignature(SECRET, true);
        var verifier = new PaymentWebhookSignature(SECRET);
        String payload = "{\"amount\":100}";
        String header = signer.sign(payload);
        assertTrue(verifier.verify(payload, header));
        assertFalse(verifier.verify(payload + " ", header));
        assertFalse(new PaymentWebhookSignature("x".repeat(32)).verify(payload, header));
    }
    @Test void localSecretsCanBeGenerated() {
        for (String secret : new String[]{null, "", "   "}) {
            var signer = new PaymentWebhookSignature(secret);
            assertTrue(signer.verify("payload", signer.sign("payload")));
        }
    }
    @Test void rejectsMissingRequiredOrShortSecret() {
        assertThrows(IllegalArgumentException.class, () -> new PaymentWebhookSignature(null, true));
        assertThrows(IllegalArgumentException.class, () -> new PaymentWebhookSignature("  ", true));
        assertThrows(IllegalArgumentException.class, () -> new PaymentWebhookSignature("short", false));
    }
    @Test void rejectsInvalidPayloadAndHeader() {
        var signer = new PaymentWebhookSignature(SECRET);
        String header = signer.sign("payload");
        assertFalse(signer.verify(null, header));
        assertFalse(signer.verify(" ", header));
        assertFalse(signer.verify("x".repeat(16385), header));
        assertFalse(signer.verify("payload", null));
        assertFalse(signer.verify("payload", "bad"));
    }
    @Test void rejectsStaleAndFutureTimestamps() {
        var signer = new PaymentWebhookSignature(SECRET);
        long now = Instant.now().getEpochSecond();
        assertFalse(signer.verify("payload", "t=" + (now - 600) + ",v1=" + "0".repeat(64)));
        assertFalse(signer.verify("payload", "t=" + (now + 600) + ",v1=" + "0".repeat(64)));
    }
}
