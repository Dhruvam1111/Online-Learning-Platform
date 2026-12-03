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
class AuthServiceBatch142Test {

    final UserRepository users=mock(UserRepository.class);final PasswordEncoder encoder=mock(PasswordEncoder.class);final JwtUtil jwt=mock(JwtUtil.class);final TokenBlacklistService blacklist=mock(TokenBlacklistService.class);final EmailService email=mock(EmailService.class);
    final AuthService service=new AuthService(users,mock(InstructorProfileRepository.class),encoder,jwt,blacklist,email);
    @Test void adminRegistrationRejectedBeforePasswordHashing(){var request=new RegisterRequest("Admin","a@example.test","password123","admin");assertEquals("Cannot self-register as an administrator",assertThrows(IllegalArgumentException.class,()->service.register(request)).getMessage());verifyNoInteractions(encoder,jwt);verify(users,never()).save(any());}
    @Test void duplicateNormalizedPhoneRejected(){var request=new RegisterRequest("Learner","s@example.test","password123","student");request.setPhoneNumber("+91 98765-43210");when(users.existsByPhoneNumber("+919876543210")).thenReturn(true);assertEquals("An account with this mobile number already exists",assertThrows(IllegalArgumentException.class,()->service.register(request)).getMessage());verify(users,never()).save(any());}
    @Test void suspendedAndRejectedAccountsCannotRequestReset(){for(String status:List.of("suspended","rejected")){User u=new User();u.setAccountStatus(status);when(users.findByEmail("a@example.test")).thenReturn(Optional.of(u));assertThrows(AccountStatusException.class,()->service.forgotPassword(new ForgotPasswordRequest(" A@example.test ")));}verifyNoInteractions(jwt,email);}
    @Test void matchingShortPasswordStillRejected(){when(jwt.validatePasswordResetToken("token")).thenReturn(true);assertEquals("Password must be at least 8 characters",assertThrows(IllegalArgumentException.class,()->service.resetPasswordWithToken(new ResetPasswordTokenRequest("token","short","short"))).getMessage());verifyNoInteractions(users,encoder);}
    @Test void logoutWithoutBearerClearsSecurityContext(){var context=org.springframework.security.core.context.SecurityContextHolder.getContext();context.setAuthentication(mock(Authentication.class));try{service.logout(new org.springframework.mock.web.MockHttpServletRequest());assertNull(org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication());verifyNoInteractions(blacklist);}finally{org.springframework.security.core.context.SecurityContextHolder.clearContext();}}

}
