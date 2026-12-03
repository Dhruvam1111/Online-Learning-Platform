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
class LlmOrchestrationServiceBatch243Test {

    @Test void unavailableHttpAndUnwritableCliInputUseLocalFallback() throws Exception {var mapper=spy(new com.fasterxml.jackson.databind.ObjectMapper());doThrow(new java.io.IOException("test input unavailable")).when(mapper).writeValue(any(java.io.File.class),any());var s=new LlmOrchestrationService(null,null,null,mapper);var http=mock(org.springframework.web.client.RestTemplate.class);org.springframework.test.util.ReflectionTestUtils.setField(s,"restTemplate",http);org.springframework.test.util.ReflectionTestUtils.setField(s,"aiServiceUrl","http://localhost:1/synthesize");when(http.postForEntity(eq("http://localhost:1/synthesize"),any(),eq(String.class))).thenReturn(org.springframework.http.ResponseEntity.ok().build());String json=org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"executePythonSynthesizer",Map.of("trajectory",Map.of("lesson_title","Routing"),"course",Map.of("title","Networks")));assertTrue(mapper.readTree(json).path("executiveSummary").asText().contains("Routing"));verify(mapper).writeValue(any(java.io.File.class),any());}

}
