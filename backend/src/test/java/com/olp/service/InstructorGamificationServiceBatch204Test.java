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
class InstructorGamificationServiceBatch204Test {

    @Test void serializationFailureRetainsCause() throws Exception {var s=new InstructorGamificationService(null,null,null,null,null,null,null);var mapper=mock(com.fasterxml.jackson.databind.ObjectMapper.class);var cause=new com.fasterxml.jackson.core.JsonProcessingException("serialization failed"){};when(mapper.writeValueAsString(any())).thenThrow(cause);org.springframework.test.util.ReflectionTestUtils.setField(s,"objectMapper",mapper);assertSame(cause,assertThrows(IllegalStateException.class,()->org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"serializeBadgeCriteria",List.of())).getCause());}

}
