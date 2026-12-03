package com.olp.controller;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import com.olp.dto.ApiResponse;
import com.olp.service.AuthService;
import static org.mockito.Mockito.*;

class AuthControllerBatch67Test {
    @Test
    void emailVerificationReturnsServiceResponse() {
        AuthService service = mock(AuthService.class);
        ApiResponse expected = new ApiResponse(true, "Email verified");
        when(service.verifyEmail("token-123")).thenReturn(expected);
        var result = new AuthController(service).verifyEmail("token-123");
        assertEquals(200, result.getStatusCode().value());
        assertSame(expected, result.getBody());
        verify(service).verifyEmail("token-123");
    }
}
