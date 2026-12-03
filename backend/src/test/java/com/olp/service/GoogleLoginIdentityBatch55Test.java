package com.olp.service;

import com.olp.dto.GoogleAuthRequest;
import com.olp.exception.InvalidCredentialsException;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GoogleLoginIdentityBatch55Test {
    private final JwtDecoder decoder = mock(JwtDecoder.class);
    private final GoogleLoginIdentity identity = new GoogleLoginIdentity("course-app", decoder);
    private final GoogleAuthRequest request = new GoogleAuthRequest(null, null, "credential");

    private Jwt validJwt() {
        Jwt jwt = mock(Jwt.class);
        when(decoder.decode("credential")).thenReturn(jwt);
        when(jwt.getClaimAsString("iss")).thenReturn("https://accounts.google.com");
        when(jwt.getClaimAsString("email")).thenReturn("student@gmail.com");
        when(jwt.getAudience()).thenReturn(List.of("course-app"));
        when(jwt.getExpiresAt()).thenReturn(Instant.now().plusSeconds(600));
        when(jwt.getSubject()).thenReturn("student-id");
        when(jwt.getClaimAsBoolean("email_verified")).thenReturn(true);
        return jwt;
    }

    @Test void invalidCredentialDoesNotCallDecoder() {
        for (String value : new String[]{null, "   ", "a".repeat(8193)}) {
            request.setIdToken(value);
            assertThrows(InvalidCredentialsException.class, () -> identity.verify(request));
        }
        verifyNoInteractions(decoder);
    }
    @Test void rejectsMissingIssuer() {
        Jwt jwt = validJwt();
        when(jwt.getClaimAsString("iss")).thenReturn(null);
        assertThrows(InvalidCredentialsException.class, () -> identity.verify(request));
    }
    @Test void rejectsUntrustedIssuer() {
        Jwt jwt = validJwt();
        when(jwt.getClaimAsString("iss")).thenReturn("https://example.org");
        assertThrows(InvalidCredentialsException.class, () -> identity.verify(request));
    }
    @Test void rejectsMissingAudience() {
        Jwt jwt = validJwt();
        when(jwt.getAudience()).thenReturn(null);
        assertThrows(InvalidCredentialsException.class, () -> identity.verify(request));
    }
    @Test void rejectsWrongAuthorizedPresenter() {
        Jwt jwt = validJwt();
        when(jwt.getClaimAsString("azp")).thenReturn("other-app");
        assertThrows(InvalidCredentialsException.class, () -> identity.verify(request));
    }
    @Test void rejectsMissingRequiredClaims() {
        Jwt jwt = validJwt();
        when(jwt.getExpiresAt()).thenReturn(null);
        assertThrows(InvalidCredentialsException.class, () -> identity.verify(request));
        when(jwt.getExpiresAt()).thenReturn(Instant.now().plusSeconds(600));
        when(jwt.getSubject()).thenReturn(null);
        assertThrows(InvalidCredentialsException.class, () -> identity.verify(request));
        when(jwt.getSubject()).thenReturn("student-id");
        when(jwt.getClaimAsString("email")).thenReturn(null);
        assertThrows(InvalidCredentialsException.class, () -> identity.verify(request));
    }
    @Test void rejectsUnmanagedExternalMailbox() {
        Jwt jwt = validJwt();
        when(jwt.getClaimAsString("email")).thenReturn("student@example.org");
        assertThrows(InvalidCredentialsException.class, () -> identity.verify(request));
        when(jwt.getClaimAsString("hd")).thenReturn("other.org");
        assertThrows(InvalidCredentialsException.class, () -> identity.verify(request));
    }
    @Test void acceptsManagedDomainAndNormalizesEmail() {
        Jwt jwt = validJwt();
        when(jwt.getClaimAsString("email")).thenReturn(" Student@Example.org ");
        when(jwt.getClaimAsString("hd")).thenReturn("EXAMPLE.ORG");
        when(jwt.getClaimAsString("azp")).thenReturn("course-app");
        when(jwt.getClaimAsString("name")).thenReturn("Student Name");
        var result = identity.verify(request);
        assertEquals("student@example.org", result.email());
        assertEquals("Student Name", result.name());
    }
    @Test void blankNameFallsBackToEmail() {
        Jwt jwt = validJwt();
        when(jwt.getClaimAsString("name")).thenReturn("   ");
        assertEquals("student@gmail.com", identity.verify(request).name());
    }
    @Test void defaultDecoderRejectsBlankWithoutNetworkAccess() {
        var configured = new GoogleLoginIdentity("course-app");
        assertThrows(InvalidCredentialsException.class,
                () -> configured.verify(new GoogleAuthRequest(null, null, "")));
    }
}
