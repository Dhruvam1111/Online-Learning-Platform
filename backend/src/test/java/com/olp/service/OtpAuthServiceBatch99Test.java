package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.service.*;
import com.olp.exception.*;
import com.olp.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.context.ApplicationEventPublisher;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class OtpAuthServiceBatch99Test {

    final UserRepository users=mock(UserRepository.class);
    final TwoFactorTokenRepository tokens=mock(TwoFactorTokenRepository.class);
    final OtpAuthService service=new OtpAuthService(tokens,users,mock(PasswordEncoder.class),mock(JwtUtil.class),mock(EmailService.class),mock(SmsService.class),mock(TokenBlacklistService.class));
    User student(){User u=new User();u.setId(4);u.setRole("student");u.setAccountStatus("active");u.setPhoneNumber("+919876543210");u.setPhoneVerified(true);return u;}
    @Test void verifiedStudentDoesNotReceiveAnotherSignupCode(){User u=student();when(users.lockForPhoneVerification(4)).thenReturn(Optional.of(u));service.sendSignupPhoneCode(4);service.verifySignupPhone(4,"123456");verifyNoInteractions(tokens);verify(users,never()).save(any());}
    @Test void signupPhoneVerificationRequiresActiveStudentAndNumber(){User u=student();when(users.lockForPhoneVerification(4)).thenReturn(Optional.of(u));u.setRole("instructor");assertThrows(AccountStatusException.class,()->service.sendSignupPhoneCode(4));u.setRole("student");u.setAccountStatus("pending");assertThrows(AccountStatusException.class,()->service.sendSignupPhoneCode(4));u.setAccountStatus("active");u.setPhoneNumber(null);assertThrows(AccountStatusException.class,()->service.sendSignupPhoneCode(4));verifyNoInteractions(tokens);}
    @Test void resetRejectsPasswordMismatchBeforeConsumingCode(){User u=student();when(users.findByPhoneNumber(u.getPhoneNumber())).thenReturn(Optional.of(u));when(users.lockForPhoneVerification(4)).thenReturn(Optional.of(u));ResetPasswordWithMobileOtpRequest r=new ResetPasswordWithMobileOtpRequest(u.getPhoneNumber(),"123456","Password123","Different123");assertThrows(IllegalArgumentException.class,()->service.resetPasswordWithMobileOtp(r));verifyNoInteractions(tokens);}
    @Test void resetRejectsPhoneChangedAfterLock(){User match=student();User locked=student();locked.setPhoneNumber("+919876543211");when(users.findByPhoneNumber(match.getPhoneNumber())).thenReturn(Optional.of(match));when(users.lockForPhoneVerification(4)).thenReturn(Optional.of(locked));ResetPasswordWithMobileOtpRequest r=new ResetPasswordWithMobileOtpRequest(match.getPhoneNumber(),"123456","Password123","Password123");assertThrows(OtpInvalidException.class,()->service.resetPasswordWithMobileOtp(r));verifyNoInteractions(tokens);}
    @Test void missingSignupChallengeCannotVerifyPhone(){User u=student();u.setPhoneVerified(false);when(users.lockForPhoneVerification(4)).thenReturn(Optional.of(u));when(tokens.findLatestUnusedByUserAndPurpose(u,"VERIFY_PHONE")).thenReturn(Optional.empty());assertThrows(OtpInvalidException.class,()->service.verifySignupPhone(4,"123456"));assertFalse(u.isPhoneVerified());verify(users,never()).save(any());}

}
