package com.olp.service;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.io.IOException;
import java.net.http.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class SmsServiceBatch39Test {
    private final HttpClient client = mock(HttpClient.class);
    private final SmsService service = new SmsService(client,new ObjectMapper());
    @SuppressWarnings("unchecked")
    private void response(int status,String body) throws Exception {
        HttpResponse<String> r = mock(HttpResponse.class);
        when(r.statusCode()).thenReturn(status); when(r.body()).thenReturn(body);
        when(client.send(any(HttpRequest.class),org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any())).thenReturn(r);
    }
    @Test void disabledAndNullProviderFailWithoutNetwork() {
        assertThrows(IllegalStateException.class,() -> service.sendOtpSms("+9112345",null,"123456",5));
        service.setProvider(null);
        assertThrows(IllegalStateException.class,() -> service.sendOtpSms("+9112345"," ","123456",5));
        assertNull(SmsService.normalizePhoneNumber(" - ( ) . "));
        assertNull(SmsService.normalizePhoneNumber(null)); verifyNoInteractions(client);
    }
    @Test void textbeltUsesFallbackKeyAndChecksSuccess() throws Exception {
        service.setProvider(" TEXTBELT "); service.setTextbeltApiKey(" "); response(200,"{\"success\":true}");
        assertDoesNotThrow(() -> service.sendOtpSms("+91 (12345)",null,"123456",5));
        verify(client).send(argThat(r -> r.uri().toString().equals("https://textbelt.com/text") && r.method().equals("POST")),org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any());
    }
    @Test void textbeltRejectsProviderFailure() throws Exception {
        service.setProvider("textbelt"); service.setTextbeltApiKey(null); response(200,"{\"success\":false,\"error\":\"quota\"}");
        assertEquals("Textbelt SMS delivery failed.",assertThrows(IllegalStateException.class,() -> service.sendOtpSms("12345","Learner","123456",5)).getMessage());
    }
    @Test void webhookRequiresConfiguredUrl() {
        service.setProvider("webhook"); service.setWebhookUrl(null);
        assertThrows(IllegalStateException.class,() -> service.sendOtpSms("12345","Learner","123456",5));
        service.setWebhookUrl(" "); assertThrows(IllegalStateException.class,() -> service.sendOtpSms("12345","Learner","123456",5));
        verifyNoInteractions(client);
    }
    @ParameterizedTest @ValueSource(ints={200,299}) void webhookAcceptsSuccessfulStatuses(int status) throws Exception {
        service.setProvider("webhook"); service.setWebhookUrl(" https://example.test/sms "); response(status,"{}");
        assertDoesNotThrow(() -> service.sendOtpSms("12345","Learner","123456",5));
        verify(client).send(argThat(r -> r.uri().toString().equals("https://example.test/sms")),org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any());
    }
    @ParameterizedTest @ValueSource(ints={199,300,500}) void webhookRejectsFailureStatuses(int status) throws Exception {
        service.setProvider("webhook"); service.setWebhookUrl("https://example.test/sms"); response(status,"{}");
        assertEquals("Webhook SMS delivery failed.",assertThrows(IllegalStateException.class,() -> service.sendOtpSms("12345","Learner","123456",5)).getMessage());
    }
    @Test void webhookTransportFailureIsReported() throws Exception {
        service.setProvider("webhook"); service.setWebhookUrl("https://example.test/sms");
        when(client.send(any(HttpRequest.class),org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any())).thenThrow(new IOException("offline"));
        assertThrows(IllegalStateException.class,() -> service.sendOtpSms("12345","Learner","123456",5));
    }
}
