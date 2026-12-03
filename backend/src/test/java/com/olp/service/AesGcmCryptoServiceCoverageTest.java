package com.olp.service;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class AesGcmCryptoServiceCoverageTest {

    @Test
    void constructorNullSecretThrowsIllegalState() {
        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> new AesGcmCryptoService(null));
        assertTrue(ex.getMessage().contains("Failed to initialize AES-GCM key"));
    }

    @Test
    void encryptAndDecryptAllBranches() {
        AesGcmCryptoService svc = new AesGcmCryptoService("my-test-secret-key-for-aes-gcm");

        assertThrows(IllegalArgumentException.class, () -> svc.encrypt(null));
        assertThrows(IllegalArgumentException.class, () -> svc.encrypt("   "));

        String encrypted = svc.encrypt("sk-secret-value");
        assertNotNull(encrypted);
        assertEquals("sk-secret-value", svc.decrypt(encrypted));

        assertThrows(IllegalStateException.class, () -> svc.decrypt("not-valid-base64!!!"));
        assertThrows(IllegalStateException.class, () -> svc.decrypt(java.util.Base64.getEncoder().encodeToString("short".getBytes())));

        ReflectionTestUtils.setField(svc, "keySpec", null);
        IllegalStateException encEx = assertThrows(IllegalStateException.class, () -> svc.encrypt("sk-secret-value"));
        assertTrue(encEx.getMessage().contains("Failed to encrypt API key"));
    }
}
