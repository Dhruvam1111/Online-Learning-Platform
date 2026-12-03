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
class OtpAuthServiceBatch174Test {

    final UserRepository users=mock(UserRepository.class);final TwoFactorTokenRepository tokens=mock(TwoFactorTokenRepository.class);
    final OtpAuthService service=new OtpAuthService(tokens,users,mock(PasswordEncoder.class),mock(JwtUtil.class),mock(EmailService.class));
    final User student=new User();
    TwoFactorToken challenge(boolean expired){student.setId(71);student.setRole("student");student.setAccountStatus("active");student.setPhoneNumber("+919876543210");student.setPhoneVerified(false);when(users.lockForPhoneVerification(71)).thenReturn(Optional.of(student));LocalDateTime now=LocalDateTime.now();TwoFactorToken t=new TwoFactorToken(student,"123456",now.minusHours(2),expired?now.minusHours(1):now.plusHours(1),"VERIFY_PHONE");when(tokens.findLatestUnusedByUserAndPurpose(student,"VERIFY_PHONE")).thenReturn(Optional.of(t));return t;}
    @Test void expiredSignupChallengeCannotVerifyPhone(){TwoFactorToken t=challenge(true);assertEquals("Invalid or expired code.",assertThrows(OtpInvalidException.class,()->service.verifySignupPhone(71,"123456")).getMessage());assertFalse(student.isPhoneVerified());assertEquals(0,t.getAttemptCount());verify(tokens,never()).save(any());verify(users,never()).save(any());}
    @Test void exhaustedSignupChallengeCannotVerifyPhone(){TwoFactorToken t=challenge(false);t.setAttemptCount(3);assertEquals("Invalid or expired code.",assertThrows(OtpInvalidException.class,()->service.verifySignupPhone(71,"123456")).getMessage());assertFalse(student.isPhoneVerified());assertEquals(3,t.getAttemptCount());verify(tokens,never()).save(any());verify(users,never()).save(any());}

}
