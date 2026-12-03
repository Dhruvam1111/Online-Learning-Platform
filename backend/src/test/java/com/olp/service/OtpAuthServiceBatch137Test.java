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
class OtpAuthServiceBatch137Test {

    final UserRepository users=mock(UserRepository.class);
    final TwoFactorTokenRepository tokens=mock(TwoFactorTokenRepository.class);
    final EmailService email=mock(EmailService.class);
    final PasswordEncoder encoder=mock(PasswordEncoder.class);
    final OtpAuthService service=new OtpAuthService(tokens,users,encoder,mock(JwtUtil.class),email,mock(SmsService.class),mock(TokenBlacklistService.class));
    RegisterRequest registration(){RegisterRequest r=new RegisterRequest("Student","student@example.com","password123","student");r.setPhoneNumber("+91 98765-43210");return r;}
    User pending(int id){User u=new User();u.setId(id);u.setRole("student");u.setAccountStatus("pending");u.setEmail("student@example.com");return u;}
    @Test void pendingRegistrationRejectsAnotherUsersPhone(){User u=pending(1),other=pending(2);when(users.findByEmail("student@example.com")).thenReturn(Optional.of(u));when(users.findByPhoneNumber("+919876543210")).thenReturn(Optional.of(other));assertEquals("An account with this mobile number already exists",assertThrows(IllegalArgumentException.class,()->service.sendRegistrationOtp(registration())).getMessage());verify(users,never()).save(any());verifyNoInteractions(tokens,email);}
    @Test void pendingRegistrationCanRetainItsOwnPhone(){User u=pending(1);when(users.findByEmail("student@example.com")).thenReturn(Optional.of(u));when(users.findByPhoneNumber("+919876543210")).thenReturn(Optional.of(u));when(users.save(u)).thenReturn(u);when(encoder.encode("password123")).thenReturn("encoded");assertNotNull(service.sendRegistrationOtp(registration()));assertEquals("+919876543210",u.getPhoneNumber());assertEquals("encoded",u.getPasswordHash());verify(tokens).save(any(TwoFactorToken.class));verify(email).sendOtpEmail(eq("student@example.com"),eq("Student"),matches("[0-9]{6}"),eq("Student Account Verification"),anyInt());}
    @Test void newRegistrationCannotReuseExistingPhone(){when(users.findByEmail("student@example.com")).thenReturn(Optional.empty());when(users.existsByPhoneNumber("+919876543210")).thenReturn(true);assertEquals("An account with this mobile number already exists",assertThrows(IllegalArgumentException.class,()->service.sendRegistrationOtp(registration())).getMessage());verify(users,never()).save(any());verifyNoInteractions(tokens,email);}
    @Test void pendingInstructorCannotRegisterAsStudent(){User u=pending(1);u.setRole("instructor");when(users.findByEmail("student@example.com")).thenReturn(Optional.of(u));assertEquals("Student registration is unavailable for this account",assertThrows(AccountStatusException.class,()->service.sendRegistrationOtp(registration())).getMessage());verifyNoInteractions(tokens,email);}

}
