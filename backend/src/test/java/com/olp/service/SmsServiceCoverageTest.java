package com.olp.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SmsServiceCoverageTest {

    @Test
    void normalizePhoneNumberAndConstructor() {
        assertNotNull(new SmsService());
        assertNull(SmsService.normalizePhoneNumber(null));
        assertNull(SmsService.normalizePhoneNumber("  -().  "));
        assertEquals("+919876543210", SmsService.normalizePhoneNumber(" +91 (987) 654-3210 "));
    }

    @Test
    @SuppressWarnings("unchecked")
    void sendOtpSmsCoversAllProvidersAndFailureBranches() throws Exception {
        HttpClient http = mock(HttpClient.class);
        SmsService svc = new SmsService(http, new ObjectMapper());

        // disabled / null provider
        svc.setProvider(null);
        assertThrows(IllegalStateException.class, () -> svc.sendOtpSms("+123", null, "123456", 5));
        svc.setProvider("disabled");
        assertThrows(IllegalStateException.class, () -> svc.sendOtpSms("+123", "   ", "123456", 5));

        // textbelt: success, failure json, exception, null/blank apiKey
        svc.setProvider("textbelt");
        svc.setTextbeltApiKey(null);
        HttpResponse<Object> okTb = mock(HttpResponse.class);
        when(okTb.body()).thenReturn("{\"success\":true}");
        when(http.send(any(HttpRequest.class), any())).thenReturn(okTb);
        svc.sendOtpSms("+123", "Alice", "123456", 5);

        svc.setTextbeltApiKey("  ");
        HttpResponse<Object> failTb = mock(HttpResponse.class);
        when(failTb.body()).thenReturn("{\"success\":false,\"error\":\"quota\"}");
        when(http.send(any(HttpRequest.class), any())).thenReturn(failTb);
        assertThrows(IllegalStateException.class, () -> svc.sendOtpSms("+123", "Alice", "123456", 5));

        svc.setTextbeltApiKey("custom-key");
        when(http.send(any(HttpRequest.class), any())).thenThrow(new RuntimeException("net"));
        assertThrows(IllegalStateException.class, () -> svc.sendOtpSms("+123", "Alice", "123456", 5));

        // webhook: null url, blank url, 200 ok, 500 error, exception
        svc.setProvider("webhook");
        svc.setWebhookUrl(null);
        assertThrows(IllegalStateException.class, () -> svc.sendOtpSms("+123", "Alice", "123456", 5));
        svc.setWebhookUrl("  ");
        assertThrows(IllegalStateException.class, () -> svc.sendOtpSms("+123", "Alice", "123456", 5));

        svc.setWebhookUrl("https://hooks.example.com/sms");
        HttpResponse<Object> okWh = mock(HttpResponse.class);
        when(okWh.statusCode()).thenReturn(200);
        reset(http);
        when(http.send(any(HttpRequest.class), any())).thenReturn(okWh);
        svc.sendOtpSms("+123", "Alice", "123456", 5);

        HttpResponse<Object> errWh199 = mock(HttpResponse.class);
        when(errWh199.statusCode()).thenReturn(199);
        when(http.send(any(HttpRequest.class), any())).thenReturn(errWh199);
        assertThrows(IllegalStateException.class, () -> svc.sendOtpSms("+123", "Alice", "123456", 5));

        HttpResponse<Object> errWh500 = mock(HttpResponse.class);
        when(errWh500.statusCode()).thenReturn(500);
        when(http.send(any(HttpRequest.class), any())).thenReturn(errWh500);
        assertThrows(IllegalStateException.class, () -> svc.sendOtpSms("+123", "Alice", "123456", 5));

        when(http.send(any(HttpRequest.class), any())).thenThrow(new RuntimeException("io"));
        assertThrows(IllegalStateException.class, () -> svc.sendOtpSms("+123", "Alice", "123456", 5));
    }
}
