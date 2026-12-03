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
class EmailServiceBatch249Test {

    @Test void receiptUsesHistoricalTaxPolicyForOrder(){var s=new EmailService(mock(org.springframework.mail.javamail.JavaMailSender.class));PaymentPolicyService policies=mock(PaymentPolicyService.class);org.springframework.test.util.ReflectionTestUtils.setField(s,"policies",policies);Map<String,Object> policy=Map.of("taxRate",new java.math.BigDecimal("0.05"));when(policies.forOrder("order249")).thenReturn(policy);when(policies.value(policy,"taxRate")).thenReturn(new java.math.BigDecimal("0.05"));java.math.BigDecimal divisor=org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"taxDivisor","order249");assertEquals(new java.math.BigDecimal("1.05"),divisor);verify(policies).forOrder("order249");}

}
