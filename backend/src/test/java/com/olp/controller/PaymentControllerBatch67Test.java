package com.olp.controller;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import com.olp.dto.PaymentTransactionResponse;
import com.olp.service.PaymentService;
import static org.mockito.Mockito.*;

class PaymentControllerBatch67Test {
    @Test
    void failedPaymentReturnsServiceResponse() {
        PaymentService service = mock(PaymentService.class);
        PaymentTransactionResponse expected = new PaymentTransactionResponse();
        expected.setOrderId("order-123");
        expected.setStatus("FAILED");
        when(service.failPayment("order-123")).thenReturn(expected);
        var result = new PaymentController(service).failPayment("order-123");
        assertEquals(200, result.getStatusCode().value());
        assertSame(expected, result.getBody());
        verify(service).failPayment("order-123");
    }
}
