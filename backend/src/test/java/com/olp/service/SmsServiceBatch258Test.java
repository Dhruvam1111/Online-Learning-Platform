package com.olp.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SuppressWarnings("unchecked")
class SmsServiceBatch258Test {
    private final HttpClient client = mock(HttpClient.class);
    private final SmsService service = new SmsService(client, new ObjectMapper());

    @Test void textbeltRejectedAndTransportFailure() throws Exception {
        service.setProvider("textbelt");
        service.setTextbeltApiKey("");
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.body()).thenReturn("{\"success\":false}");
        when(client.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenReturn(response).thenThrow(new IOException("offline"));
        assertEquals("Textbelt SMS delivery failed.", assertThrows(IllegalStateException.class,
                () -> service.sendOtpSms("+919876543210", null, "123456", 5)).getMessage());
        assertThrows(IllegalStateException.class,
                () -> service.sendOtpSms("+919876543210", "Learner", "123456", 5));
        verify(client, times(2)).send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class));
    }

    @Test void webhookRequiresUrlAndRejectsFailedResponses() throws Exception {
        service.setProvider("webhook");
        service.setWebhookUrl(null);
        assertThrows(IllegalStateException.class, () -> service.sendOtpSms("1234567890", "A", "123456", 5));
        service.setWebhookUrl(" ");
        assertThrows(IllegalStateException.class, () -> service.sendOtpSms("1234567890", "A", "123456", 5));
        verifyNoInteractions(client);
        service.setWebhookUrl("https://example.invalid/sms");
        HttpResponse<String> informational = mock(HttpResponse.class);
        HttpResponse<String> redirect = mock(HttpResponse.class);
        HttpResponse<String> success = mock(HttpResponse.class);
        when(informational.statusCode()).thenReturn(199);
        when(redirect.statusCode()).thenReturn(300);
        when(success.statusCode()).thenReturn(204);
        when(client.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenReturn(informational, redirect, success).thenThrow(new IOException("offline"));
        assertThrows(IllegalStateException.class, () -> service.sendOtpSms("1234567890", "A", "123456", 5));
        assertThrows(IllegalStateException.class, () -> service.sendOtpSms("1234567890", "A", "123456", 5));
        assertDoesNotThrow(() -> service.sendOtpSms("1234567890", "A", "123456", 5));
        assertThrows(IllegalStateException.class, () -> service.sendOtpSms("1234567890", "A", "123456", 5));
    }
}
