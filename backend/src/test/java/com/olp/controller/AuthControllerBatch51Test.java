package com.olp.controller;

import com.olp.dto.*;
import com.olp.entity.User;
import com.olp.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.http.HttpStatus;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthControllerBatch51Test {
    private final AuthService service = mock(AuthService.class);
    private final AuthController controller = new AuthController(service);

    @Test void googleLoginReturnsServiceResponse() {
        GoogleAuthRequest request = mock(GoogleAuthRequest.class);
        AuthResponse expected = mock(AuthResponse.class);
        when(service.loginOrRegisterWithGoogle(request)).thenReturn(expected);
        assertSame(expected, controller.loginWithGoogle(request).getBody());
    }
    @Test void passwordResetRequestDelegates() {
        ForgotPasswordRequest request = mock(ForgotPasswordRequest.class);
        var expected = Map.of("message", "Request accepted");
        when(service.forgotPassword(request)).thenReturn(expected);
        assertEquals(expected, controller.requestPasswordReset(request).getBody());
        assertEquals(expected, controller.forgotPassword(request).getBody());
        verify(service, times(2)).forgotPassword(request);
    }
    @Test void resetConfirmationAndAliasDelegate() {
        ResetPasswordTokenRequest request = mock(ResetPasswordTokenRequest.class);
        var expected = Map.of("message", "Password changed");
        when(service.resetPasswordWithToken(request)).thenReturn(expected);
        assertEquals(expected, controller.confirmPasswordReset(request).getBody());
        assertEquals(expected, controller.resetPassword(request).getBody());
        verify(service, times(2)).resetPasswordWithToken(request);
    }
    @Test void logoutDelegatesAndReturnsMessage() {
        var request = new MockHttpServletRequest();
        var response = controller.logout(request);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Logged out successfully", response.getBody().get("message"));
        verify(service).logout(request);
    }
    @Test void meUsesAuthenticatedPrincipal() {
        Authentication auth = mock(Authentication.class);
        User user = new User();
        UserResponse expected = mock(UserResponse.class);
        when(auth.getPrincipal()).thenReturn(user);
        when(service.getCurrentUser(user)).thenReturn(expected);
        assertSame(expected, controller.me(auth).getBody());
        verify(service).getCurrentUser(user);
    }
}
