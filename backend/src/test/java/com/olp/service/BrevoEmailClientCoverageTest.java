package com.olp.service;

import com.olp.exception.MailDeliveryException;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class BrevoEmailClientCoverageTest {

    private RestTemplateBuilder builderReturning(RestTemplate restTemplate) {
        RestTemplateBuilder builder = mock(RestTemplateBuilder.class);
        when(builder.setConnectTimeout(any(Duration.class))).thenReturn(builder);
        when(builder.setReadTimeout(any(Duration.class))).thenReturn(builder);
        when(builder.build()).thenReturn(restTemplate);
        return builder;
    }

    @Test
    void constructorAndIsConfiguredBranches() {
        RestTemplate rt = mock(RestTemplate.class);
        RestTemplateBuilder builder = builderReturning(rt);

        BrevoEmailClient allNull = new BrevoEmailClient(builder, null, null, null);
        assertFalse(allNull.isConfigured());
        assertThrows(MailDeliveryException.class, () -> allNull.sendHtml("to@test.com", "To", "Subj", "<p>hi</p>"));

        BrevoEmailClient missingFrom = new BrevoEmailClient(builder, " key ", "  ", "   ");
        assertFalse(missingFrom.isConfigured());

        BrevoEmailClient configured = new BrevoEmailClient(builder, " key ", " from@test.com ", " Custom ");
        assertTrue(configured.isConfigured());
    }

    @Test
    void sendHtmlSuccessAndRestClientException() {
        RestTemplate rt = mock(RestTemplate.class);
        BrevoEmailClient client = new BrevoEmailClient(builderReturning(rt), "api-key", "from@test.com", "Focotech");

        when(rt.postForEntity(anyString(), any(HttpEntity.class), eq(String.class)))
                .thenReturn(ResponseEntity.ok("ok"));

        client.sendHtml("to@test.com", null, "Subject", "<p>1</p>");
        client.sendHtml("to@test.com", "   ", "Subject", "<p>2</p>");
        client.sendHtml("to@test.com", " Alice ", "Subject", "<p>3</p>");

        verify(rt, times(3)).postForEntity(eq("https://api.brevo.com/v3/smtp/email"), any(HttpEntity.class), eq(String.class));

        when(rt.postForEntity(anyString(), any(HttpEntity.class), eq(String.class)))
                .thenThrow(new RestClientException("boom"));
        MailDeliveryException ex = assertThrows(MailDeliveryException.class,
                () -> client.sendHtml("to@test.com", "Alice", "Subject", "<p>fail</p>"));
        assertTrue(ex.getMessage().contains("Email provider"));
    }
}
