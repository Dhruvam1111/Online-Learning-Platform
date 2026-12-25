package com.olp.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

/** Razorpay signs the exact webhook body with the secret configured in its dashboard. */
@Component
@ConditionalOnProperty(name = "payments.provider", havingValue = "razorpay")
public class RazorpayWebhookSignature implements PaymentWebhookAuthenticator {
    private final String secret;

    public RazorpayWebhookSignature(@Value("${payments.razorpay.webhook-secret:}") String secret) {
        if (secret == null || secret.isBlank())
            throw new IllegalArgumentException("payments.provider=razorpay requires PAYMENTS_RAZORPAY_WEBHOOK_SECRET.");
        this.secret = secret.trim();
    }

    /** Only the simulator creates its own events. */
    @Override
    public String sign(String payload) {
        throw new IllegalStateException("Simulated payment events are disabled while Razorpay is enabled.");
    }

    @Override
    public boolean verify(String payload, String header) {
        return payload != null && !payload.isBlank() && matches(payload, header, secret);
    }

    static boolean matches(String message, String signature, String key) {
        if (signature == null || !signature.matches("[a-fA-F0-9]{64}")) return false;
        return MessageDigest.isEqual(hmac(message, key), HexFormat.of().parseHex(signature));
    }

    static byte[] hmac(String message, String key) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return mac.doFinal(message.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
