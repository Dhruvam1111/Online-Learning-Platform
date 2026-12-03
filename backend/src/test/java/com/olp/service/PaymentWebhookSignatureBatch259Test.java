package com.olp.service;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import static org.junit.jupiter.api.Assertions.*;

class PaymentWebhookSignatureBatch259Test {
    @Test void verifiesAuthenticPayloadAndRejectsTampering() {
        PaymentWebhookSignature signature = new PaymentWebhookSignature("01234567890123456789012345678901");
        String valid = signature.sign("payload");
        assertTrue(signature.verify("payload", valid));
        assertFalse(signature.verify("changed payload", valid));
        assertFalse(signature.verify("payload", "malformed"));
        assertFalse(signature.verify("payload", null));
    }

    @Test void verificationRejectsInvalidInternalKey() {
        PaymentWebhookSignature signature = new PaymentWebhookSignature("01234567890123456789012345678901");
        String valid = signature.sign("payload");
        ReflectionTestUtils.setField(signature, "key", new byte[0]);
        assertThrows(IllegalArgumentException.class, () -> signature.sign("payload"));
        assertFalse(signature.verify("payload", valid));
    }
}
