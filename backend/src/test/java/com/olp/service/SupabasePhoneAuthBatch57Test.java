package com.olp.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.*;
import org.springframework.web.server.ResponseStatusException;
import java.net.URI;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SupabasePhoneAuthBatch57Test {
    private final RestTemplate client = mock(RestTemplate.class);
    private SupabasePhoneAuth auth(String url, String key) {
        RestTemplateBuilder builder = mock(RestTemplateBuilder.class, RETURNS_SELF);
        when(builder.build()).thenReturn(client);
        return new SupabasePhoneAuth(builder, url, key);
    }
    private SupabasePhoneAuth auth() { return auth("https://example.test/", "test-key"); }
    private void expectStatus(int status, org.junit.jupiter.api.function.Executable action) {
        assertEquals(status, assertThrows(ResponseStatusException.class, action).getStatusCode().value());
    }
    @Test void invalidConfigurationRejectsRequestBeforeHttp() {
        expectStatus(503, () -> auth("http://example.test", "test-key").send("+15550102030", true));
        expectStatus(503, () -> auth("https://example.test", " ").send("+15550102030", true));
        verifyNoInteractions(client);
    }
    @Test void nullResponseIsInvalidCode() {
        expectStatus(401, () -> auth().verify("+15550102030", "123456"));
    }
    @Test void malformedUserIdIsInvalidCode() throws Exception {
        JsonNode payload = new ObjectMapper().readTree("{\"user\":{\"phone_confirmed_at\":\"2026-01-01\",\"phone\":\"+15550102030\",\"id\":\"invalid\"}}");
        when(client.postForObject(eq(URI.create("https://example.test/auth/v1/verify")), any(), eq(JsonNode.class))).thenReturn(payload);
        expectStatus(401, () -> auth().verify("+15550102030", "123456"));
    }
    @ParameterizedTest @ValueSource(ints={400,403,422,429,404})
    void verificationHttpErrorsAreMapped(int code) {
        when(client.postForObject(any(URI.class), any(), eq(JsonNode.class))).thenThrow(new HttpClientErrorException(HttpStatus.valueOf(code)));
        expectStatus(code == 429 ? 429 : code == 404 ? 503 : 401, () -> auth().verify("+15550102030", "123456"));
    }
    @Test void sendClientErrorIsUnavailable() {
        when(client.postForObject(any(URI.class), any(), eq(JsonNode.class))).thenThrow(new HttpClientErrorException(HttpStatus.BAD_REQUEST));
        expectStatus(503, () -> auth().send("+15550102030", true));
    }
    @Test void networkFailureIsUnavailable() {
        when(client.postForObject(any(URI.class), any(), eq(JsonNode.class))).thenThrow(new ResourceAccessException("offline"));
        expectStatus(503, () -> auth().send("+15550102030", false));
    }
}
