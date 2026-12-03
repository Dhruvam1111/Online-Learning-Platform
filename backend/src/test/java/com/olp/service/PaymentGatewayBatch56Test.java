package com.olp.service;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentGatewayBatch56Test {
    @Test void currencyOverloadDelegatesToOriginalRefundMethod() {
        PaymentGateway delegate = mock(PaymentGateway.class);
        BigDecimal amount = new BigDecimal("19.99");
        when(delegate.executeRefund("payment-1", amount, "duplicate")).thenReturn("refund-1");

        PaymentGateway gateway = (PaymentGateway) Proxy.newProxyInstance(
                PaymentGateway.class.getClassLoader(),
                new Class<?>[]{PaymentGateway.class},
                (proxy, method, args) -> method.isDefault()
                        ? InvocationHandler.invokeDefault(proxy, method, args)
                        : method.invoke(delegate, args)
        );

        assertEquals("refund-1", gateway.executeRefund("payment-1", amount, "INR", "duplicate"));
        verify(delegate).executeRefund("payment-1", amount, "duplicate");
    }
}
