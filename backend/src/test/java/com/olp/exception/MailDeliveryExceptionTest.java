package com.olp.exception;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MailDeliveryExceptionTest {

    @Test
    void constructorWithMessage() {
        MailDeliveryException exception =
                new MailDeliveryException("Email failed");

        assertEquals("Email failed", exception.getMessage());
        assertTrue(exception.isSmtpConfigured());
    }

    @Test
    void constructorWithSmtpConfigured() {
        MailDeliveryException exception =
                new MailDeliveryException("Delivery failed", true);

        assertEquals("Delivery failed", exception.getMessage());
        assertTrue(exception.isSmtpConfigured());
    }

    @Test
    void constructorWithSmtpNotConfigured() {
        MailDeliveryException exception =
                new MailDeliveryException("SMTP unavailable", false);

        assertEquals("SMTP unavailable", exception.getMessage());
        assertFalse(exception.isSmtpConfigured());
    }

    @Test
    void constructorWithCause() {
        Throwable cause =
                new RuntimeException("Connection failed");

        MailDeliveryException exception =
                new MailDeliveryException("Email failed", cause);

        assertEquals("Email failed", exception.getMessage());
        assertSame(cause, exception.getCause());
        assertTrue(exception.isSmtpConfigured());
    }
}