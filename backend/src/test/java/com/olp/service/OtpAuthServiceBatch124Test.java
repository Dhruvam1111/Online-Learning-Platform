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
class OtpAuthServiceBatch124Test {

    final TwoFactorTokenRepository tokens=mock(TwoFactorTokenRepository.class);
    final UserRepository users=mock(UserRepository.class);
    final PasswordEncoder encoder=mock(PasswordEncoder.class);
    final JwtUtil jwt=mock(JwtUtil.class);
    final EmailService mail=mock(EmailService.class);
    void missingRegistration(OtpAuthService service){when(users.findByEmail("gone@example.test")).thenReturn(Optional.empty());assertEquals("Email does not exist. No registration found for this email address.",assertThrows(ResourceNotFoundException.class,()->service.resendRegistrationOtp(" GONE@example.test ")).getMessage());verifyNoInteractions(tokens,mail);}
    @Test void legacyConstructorWithBlacklistRejectsUnknownRegistration(){missingRegistration(new OtpAuthService(tokens,users,encoder,jwt,mail,mock(TokenBlacklistService.class)));}
    @Test void legacyConstructorWithDefaultBlacklistRejectsUnknownRegistration(){missingRegistration(new OtpAuthService(tokens,users,encoder,jwt,mail));}

}
