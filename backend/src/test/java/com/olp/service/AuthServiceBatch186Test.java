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
class AuthServiceBatch186Test {

    final UserRepository users=mock(UserRepository.class);final PasswordEncoder encoder=mock(PasswordEncoder.class);final JwtUtil jwt=mock(JwtUtil.class);final TokenBlacklistService blacklist=mock(TokenBlacklistService.class);final AuthService service=new AuthService(users,mock(InstructorProfileRepository.class),encoder,jwt,blacklist,mock(EmailService.class));
    @Test void rejectedInstructorCannotLogIn(){User u=new User();u.setId(184);u.setAccountStatus("rejected");u.setPasswordHash("hash");when(users.findByEmail("u@example.test")).thenReturn(Optional.of(u));when(encoder.matches("password123","hash")).thenReturn(true);assertEquals("Your instructor application was rejected",assertThrows(AccountStatusException.class,()->service.login(new LoginRequest("u@example.test","password123"))).getMessage());verifyNoInteractions(jwt);}
    @Test void successfulResetInvalidatesCachedIdentity(){User u=new User();u.setId(184);var cache=mock(com.olp.security.UserSecurityIdentityCache.class);org.springframework.test.util.ReflectionTestUtils.setField(service,"userCache",cache);when(jwt.validatePasswordResetToken("token")).thenReturn(true);when(jwt.getUserIdFromToken("token")).thenReturn(184);when(users.findById(184)).thenReturn(Optional.of(u));when(encoder.encode("password123")).thenReturn("new-hash");service.resetPasswordWithToken(new ResetPasswordTokenRequest("token","password123","password123"));assertEquals("new-hash",u.getPasswordHash());verify(cache).invalidate(184);verify(users).save(u);verify(blacklist).blacklistToken("token");verify(blacklist).revokeAllUserTokens(184);}

}
