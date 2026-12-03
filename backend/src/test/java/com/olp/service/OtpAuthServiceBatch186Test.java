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
class OtpAuthServiceBatch186Test {

    final OtpAuthService service=new OtpAuthService(mock(TwoFactorTokenRepository.class),mock(UserRepository.class),mock(PasswordEncoder.class),mock(JwtUtil.class),mock(EmailService.class));
    @Test void recognizedTestDomainsDoNotRequireDnsLookup(){for(String domain:List.of("random.com","focotech.com","test.com")){Boolean result=org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"isDomainDeliverable","user@"+domain);assertEquals(Boolean.TRUE,result,domain);}}

}
