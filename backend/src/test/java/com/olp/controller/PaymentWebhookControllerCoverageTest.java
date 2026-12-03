package com.olp.controller;

import com.olp.service.PaymentWebhookService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import java.util.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentWebhookControllerCoverageTest {
    private final PaymentWebhookService service = mock(PaymentWebhookService.class);
    private final PaymentWebhookController controller = new PaymentWebhookController(service);

    @Test void acceptedWebhookReturnsSuccess() {
        when(service.processWebhook("payload", "signature")).thenReturn(true);
        var response = controller.handleWebhook("payload", "signature");
        assertEquals(200, response.getStatusCode().value());
        assertEquals(Map.of("status", "success", "message", "Webhook event processed"), response.getBody());
        verify(service).processWebhook("payload", "signature");
    }
    @Test void rejectedWebhookReturnsBadRequest() {
        when(service.processWebhook("payload", "bad")).thenReturn(false);
        var response = controller.handleWebhook("payload", "bad");
        assertEquals(400, response.getStatusCode().value());
        assertEquals(Map.of("status", "error", "message", "Invalid webhook signature or payload"), response.getBody());
        verify(service).processWebhook("payload", "bad");
    }
    @Test void absentSignatureIsPassedToService() {
        var response = controller.handleWebhook("payload", null);
        assertEquals(400, response.getStatusCode().value());
        verify(service).processWebhook("payload", null);
    }
}
