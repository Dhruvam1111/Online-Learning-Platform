package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import com.olp.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.mock.web.MockMultipartFile;
import org.mockito.ArgumentCaptor;
import java.util.*;
import java.time.*;
import java.sql.ResultSet;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class SmsServiceBatch145Test {

    final java.net.http.HttpClient client=mock(java.net.http.HttpClient.class);final SmsService service=new SmsService(client,new com.fasterxml.jackson.databind.ObjectMapper());
    @SuppressWarnings("unchecked") void response(int status,String body) throws Exception {java.net.http.HttpResponse<String> r=mock(java.net.http.HttpResponse.class);when(r.statusCode()).thenReturn(status);when(r.body()).thenReturn(body);when(client.send(any(java.net.http.HttpRequest.class),org.mockito.ArgumentMatchers.<java.net.http.HttpResponse.BodyHandler<String>>any())).thenReturn(r);}
    @Test void textbeltRejectionIsReported() throws Exception {service.setProvider("textbelt");response(200,"{\"success\":false,\"error\":\"quota exceeded\"}");assertEquals("Textbelt SMS delivery failed.",assertThrows(IllegalStateException.class,()->service.sendOtpSms("+15550101010","Learner","123456",5)).getMessage());}
    @Test void webhookWithoutUrlFailsBeforeSending(){service.setProvider("webhook");service.setWebhookUrl(" ");assertEquals("Webhook SMS delivery failed.",assertThrows(IllegalStateException.class,()->service.sendOtpSms("+15550101010",null,"123456",5)).getMessage());verifyNoInteractions(client);}
    @Test void webhookServerErrorFails() throws Exception {service.setProvider("webhook");service.setWebhookUrl("https://example.test/sms");response(503,"");assertEquals("Webhook SMS delivery failed.",assertThrows(IllegalStateException.class,()->service.sendOtpSms("+15550101010","Learner","123456",5)).getMessage());}
    @Test void textbeltTransportFailureIsReported() throws Exception {service.setProvider("textbelt");when(client.send(any(java.net.http.HttpRequest.class),org.mockito.ArgumentMatchers.<java.net.http.HttpResponse.BodyHandler<String>>any())).thenThrow(new java.io.IOException("offline"));assertEquals("Textbelt SMS delivery failed.",assertThrows(IllegalStateException.class,()->service.sendOtpSms("+15550101010","Learner","123456",5)).getMessage());}

}
