package com.olp.exception;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PaymentOrderExpiredExceptionTest {

    @Test
    void constructorPreservesMessage() {
        PaymentOrderExpiredException exception =
                new PaymentOrderExpiredException(
                        "Payment order expired"
                );

        assertEquals(
                "Payment order expired",
                exception.getMessage()
        );

        assertInstanceOf(
                IllegalStateException.class,
                exception
        );
    }
}