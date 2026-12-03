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
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class AuthServiceBatch113Test {

    final UserRepository users=mock(UserRepository.class);
    final JwtUtil jwt=mock(JwtUtil.class);
    final PasswordEncoder passwords=mock(PasswordEncoder.class);
    final TokenBlacklistService blacklist=mock(TokenBlacklistService.class);
    final AuthService service=new AuthService(users,mock(InstructorProfileRepository.class),passwords,jwt,blacklist,mock(EmailService.class));
    @Test void normalizedUnknownEmailIsRejected(){
        when(users.findByEmail("missing@example.test")).thenReturn(Optional.empty());
        assertEquals("Invalid email or password",assertThrows(InvalidCredentialsException.class,()->service.login(new LoginRequest(" MISSING@example.test ","password"))).getMessage());
        verify(users).findByEmail("missing@example.test");verifyNoInteractions(passwords,jwt);
    }
    @Test void verificationTokenForDeletedUserFails(){
        when(jwt.validateToken("verify")).thenReturn(true);when(jwt.getPurposeFromToken("verify")).thenReturn("VERIFY_EMAIL");when(jwt.getUserIdFromToken("verify")).thenReturn(15);when(users.findById(15)).thenReturn(Optional.empty());
        assertEquals("User not found",assertThrows(ResourceNotFoundException.class,()->service.verifyEmail("verify")).getMessage());
        verify(users,never()).save(any());
    }
    @Test void resetTokenForDeletedUserDoesNotChangePassword(){
        when(jwt.validatePasswordResetToken("reset")).thenReturn(true);when(jwt.getUserIdFromToken("reset")).thenReturn(16);when(users.findById(16)).thenReturn(Optional.empty());
        assertEquals("User not found",assertThrows(ResourceNotFoundException.class,()->service.resetPasswordWithToken(new ResetPasswordTokenRequest("reset","NewPass123","NewPass123"))).getMessage());
        verify(users,never()).save(any());verifyNoInteractions(passwords);verify(blacklist,never()).blacklistToken(anyString());
    }

}
