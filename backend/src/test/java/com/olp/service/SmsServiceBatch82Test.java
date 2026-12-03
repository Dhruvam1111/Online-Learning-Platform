package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.*;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.net.http.*;
class SmsServiceBatch82Test {
    private final HttpClient client = mock(HttpClient.class);
    private final SmsService service = new SmsService(client,new com.fasterxml.jackson.databind.ObjectMapper());
    @Test void textbeltRejectionThrowsDeliveryError() throws Exception {
        service.setProvider("textbelt");
        @SuppressWarnings("unchecked") HttpResponse<String> response = mock(HttpResponse.class);
        when(response.body()).thenReturn("{\"success\":false,\"error\":\"rejected\"}");
        when(client.send(any(HttpRequest.class), org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any())).thenReturn(response);
        assertEquals("Textbelt SMS delivery failed.",assertThrows(IllegalStateException.class, () -> service.sendOtpSms("+911234567890","Test","123456",5)).getMessage());
    }
    @Test void missingWebhookConfigurationRejected() {
        service.setProvider("webhook"); service.setWebhookUrl("");
        assertEquals("Webhook SMS delivery failed.",assertThrows(IllegalStateException.class, () -> service.sendOtpSms("+911234567890","Test","123456",5)).getMessage());
        verifyNoInteractions(client);
    }
    @Test void webhookHttpFailureRejected() throws Exception {
        service.setProvider("webhook"); service.setWebhookUrl("https://example.test/sms");
        @SuppressWarnings("unchecked") HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(503);
        when(client.send(any(HttpRequest.class), org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any())).thenReturn(response);
        assertEquals("Webhook SMS delivery failed.",assertThrows(IllegalStateException.class, () -> service.sendOtpSms("+911234567890","Test","123456",5)).getMessage());
    }
}
