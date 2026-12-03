package com.olp.service;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentGatewayBatch56Test {
    @Test void currencyOverloadDelegatesToOriginalRefundMethod() {
        PaymentGateway gateway = mock(PaymentGateway.class);
        BigDecimal amount = new BigDecimal("19.99");
        when(gateway.executeRefund("payment-1", amount, "duplicate")).thenReturn("refund-1");
        doCallRealMethod().when(gateway).executeRefund("payment-1", amount, "INR", "duplicate");
        assertEquals("refund-1", gateway.executeRefund("payment-1", amount, "INR", "duplicate"));
        verify(gateway).executeRefund("payment-1", amount, "duplicate");
    }
}
