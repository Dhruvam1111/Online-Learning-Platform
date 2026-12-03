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
class LlmOrchestrationServiceBatch248Test {

    @Test void ragEmptyHttpBodyUsesGroundedFallbackWithoutNetwork(){var s=new LlmOrchestrationService(null,null,null,new com.fasterxml.jackson.databind.ObjectMapper());var http=mock(org.springframework.web.client.RestTemplate.class);org.springframework.test.util.ReflectionTestUtils.setField(s,"restTemplate",http);org.springframework.test.util.ReflectionTestUtils.setField(s,"aiServiceUrl","http://localhost:1");when(http.postForEntity(eq("http://localhost:1/assistant/ask-with-pdf"),any(),eq(com.fasterxml.jackson.databind.JsonNode.class))).thenReturn(org.springframework.http.ResponseEntity.ok().build());var result=s.askWithPdfRag("Routing?",null," "," "," "," ",null);assertEquals("DETERMINISTIC_FALLBACK",result.getMode());assertEquals("Course Content",result.getContextTitle());assertTrue(result.getAnswer().contains("Routing?"));verify(http).postForEntity(eq("http://localhost:1/assistant/ask-with-pdf"),any(),eq(com.fasterxml.jackson.databind.JsonNode.class));}

}
