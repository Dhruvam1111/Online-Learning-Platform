package com.olp.service;
import org.springframework.test.util.ReflectionTestUtils;

import com.olp.dto.*;
import com.olp.entity.TwoFactorToken;
import com.olp.entity.User;
import com.olp.exception.*;
import com.olp.repository.TwoFactorTokenRepository;
import com.olp.repository.UserRepository;
import com.olp.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OtpAuthServiceBatch73Test {

        @Mock
        private TwoFactorTokenRepository tokenRepository;
        @Mock
        private UserRepository userRepository;
        @Mock
        private PasswordEncoder passwordEncoder;
        @Mock
        private JwtUtil jwtUtil;
        @Mock
        private EmailService emailService;
        @Mock
        private SmsService smsService;
        @Mock
        private SupabasePhoneAuth supabasePhoneAuth;

        @InjectMocks
        private OtpAuthService otpAuthService;

        // ---------- helpers ----------

        private User user(Integer id, String email, String role, String status) {
                User u = new User("Test User", email, "oldhash", role, status);
                u.setId(id);
                return u;
        }

        private TwoFactorToken token(User u, String code, String purpose, int attempts, boolean expired) {
                LocalDateTime now = LocalDateTime.now();
                TwoFactorToken t = new TwoFactorToken(
                                u, code, now.minusMinutes(5), expired ? now.minusMinutes(1) : now.plusMinutes(10),
                                purpose);
                t.setAttemptCount(attempts);
                return t;
        }

        private RegisterRequest registerRequest(String name, String email, String password) {
                RegisterRequest r = new RegisterRequest();
                r.setName(name);
                r.setEmail(email);
                r.setPassword(password);
                r.setRole("student");
                return r;
        }

        private void assertFreshToken(TwoFactorToken t, User owner, String purpose, LocalDateTime before,
                        LocalDateTime after) {
                assertSame(owner, t.getUser());
                assertEquals(purpose, t.getPurpose());
                assertTrue(t.getOtpCode().matches("\\d{6}"), "OTP must be 6 digits but was " + t.getOtpCode());
                assertFalse(t.isUsed());
                assertEquals(0, t.getAttemptCount());
                assertFalse(t.getExpiresAt().isBefore(before.plusMinutes(10)));
                assertFalse(t.getExpiresAt().isAfter(after.plusMinutes(10)));
        }

        // =====================================================================
        // sendRegistrationOtp
        // =====================================================================
@Test void rejectsInvalidInternationalPhoneNumbers() {
    for (String phone:java.util.Arrays.asList(null,"12345678","+0123456789","+123","+1234567890123456")) {
        assertThrows(IllegalArgumentException.class,()->ReflectionTestUtils.invokeMethod(otpAuthService,"internationalPhone",(Object)phone));
    }
    assertEquals("+919876543210",ReflectionTestUtils.invokeMethod(otpAuthService,"internationalPhone","+919876543210"));
}
@Test void masksShortAndInternationalPhoneNumbers() {
    assertEquals("***",ReflectionTestUtils.invokeMethod(otpAuthService,"maskPhone",(Object)null));
    assertEquals("***34",ReflectionTestUtils.invokeMethod(otpAuthService,"maskPhone","1234"));
    assertEquals("***23",ReflectionTestUtils.invokeMethod(otpAuthService,"maskPhone","+123"));
    assertEquals("+91****10",ReflectionTestUtils.invokeMethod(otpAuthService,"maskPhone","+919876543210"));
    assertEquals("98****10",ReflectionTestUtils.invokeMethod(otpAuthService,"maskPhone","9876543210"));
}
@Test void shortEmailLocalPartIsMasked() {
    assertEquals("a***@example.com",ReflectionTestUtils.invokeMethod(otpAuthService,"maskEmail","a@example.com"));
    assertEquals("ab***@example.com",ReflectionTestUtils.invokeMethod(otpAuthService,"maskEmail","abc@example.com"));
}
}
