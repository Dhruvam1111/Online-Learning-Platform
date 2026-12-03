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
class InstructorPayoutStatementServiceBatch187Test {

    final InstructorPayoutStatementService service=new InstructorPayoutStatementService(mock(InstructorPayoutStatementRepository.class),mock(CourseRepository.class),mock(PaymentRepository.class),mock(InstructorPayoutRepository.class),mock(UserRepository.class),mock(WalletRepository.class),mock(PaymentPolicyService.class),mock(FinancialGovernanceService.class),mock(InstructorPayoutAccountService.class),mock(PaymentAuditService.class),mock(PayoutStatementPdfRenderer.class));
    @Test void statementSerializationFailureHasExplicitError() throws Exception {var mapper=mock(com.fasterxml.jackson.databind.ObjectMapper.class);org.springframework.test.util.ReflectionTestUtils.setField(service,"objectMapper",mapper);when(mapper.writeValueAsString(any())).thenThrow(new com.fasterxml.jackson.core.JsonProcessingException("serialization failed"){});var ex=assertThrows(IllegalStateException.class,()->org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"serializeLineItems",List.of()));assertEquals("Failed to serialize statement line items.",ex.getMessage());assertTrue(ex.getCause() instanceof com.fasterxml.jackson.core.JsonProcessingException);}

}
