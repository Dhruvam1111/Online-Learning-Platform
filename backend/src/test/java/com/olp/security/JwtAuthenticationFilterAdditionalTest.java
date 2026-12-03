
package com.olp.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.olp.entity.User;
import com.olp.repository.UserRepository;
import com.olp.service.TokenBlacklistService;

import jakarta.servlet.FilterChain;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Date;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtAuthenticationFilterAdditionalTest {

    private JwtUtil jwtUtil;
    private UserRepository userRepository;
    private TokenBlacklistService blacklistService;
    private ObjectMapper objectMapper;
    private FilterChain chain;

    private JwtAuthenticationFilter filter;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;

    @BeforeEach
    void setUp() {
        jwtUtil = mock(JwtUtil.class);
        userRepository = mock(UserRepository.class);
        blacklistService = mock(TokenBlacklistService.class);
        chain = mock(FilterChain.class);

        objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule());

        filter = new JwtAuthenticationFilter(
                jwtUtil,
                userRepository,
                objectMapper,
                blacklistService
        );

        request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer token");

        response = new MockHttpServletResponse();

        SecurityContextHolder.clearContext();

        when(jwtUtil.validateToken("token"))
                .thenReturn(true);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void givenValidClaims() {
        when(jwtUtil.getUserIdFromToken("token"))
                .thenReturn(5);

        when(jwtUtil.getRoleFromToken("token"))
                .thenReturn("student");

        when(jwtUtil.getPurposeFromToken("token"))
                .thenReturn("ACCESS");
    }

    @Test
    void blacklistedTokenReturnsUnauthorized() throws Exception {

        when(blacklistService.isTokenBlacklisted("token"))
                .thenReturn(true);

        filter.doFilter(request, response, chain);

        assertEquals(401, response.getStatus());

        assertTrue(response.getContentAsString()
                .contains("Token has been revoked"));

        assertNull(SecurityContextHolder.getContext()
                .getAuthentication());

        verifyNoInteractions(chain, userRepository);
    }

    @Test
    void nullUserIdContinuesUnauthenticated() throws Exception {

        when(jwtUtil.getUserIdFromToken("token"))
                .thenReturn(null);

        when(jwtUtil.getRoleFromToken("token"))
                .thenReturn("student");

        filter.doFilter(request, response, chain);

        assertNull(SecurityContextHolder.getContext()
                .getAuthentication());

        verify(chain).doFilter(request, response);
        verifyNoInteractions(userRepository);
    }

    @Test
    void nullRoleContinuesUnauthenticated() throws Exception {

        when(jwtUtil.getUserIdFromToken("token"))
                .thenReturn(5);

        when(jwtUtil.getRoleFromToken("token"))
                .thenReturn(null);

        filter.doFilter(request, response, chain);

        assertNull(SecurityContextHolder.getContext()
                .getAuthentication());

        verify(chain).doFilter(request, response);
        verifyNoInteractions(userRepository);
    }

    @Test
    void unsupportedRoleReturnsUnauthorized() throws Exception {

        givenValidClaims();

        when(jwtUtil.getRoleFromToken("token"))
                .thenReturn("unknown");

        filter.doFilter(request, response, chain);

        assertEquals(401, response.getStatus());

        assertTrue(response.getContentAsString()
                .contains("A login token is required"));

        assertNull(SecurityContextHolder.getContext()
                .getAuthentication());

        verifyNoInteractions(chain, userRepository);
    }

    @Test
    void revokedUserSessionReturnsUnauthorized() throws Exception {

        givenValidClaims();

        Date issuedAt = new Date();

        when(jwtUtil.getIssuedAtFromToken("token"))
                .thenReturn(issuedAt);

        when(blacklistService.isUserTokenRevoked(5, issuedAt))
                .thenReturn(true);

        filter.doFilter(request, response, chain);

        assertEquals(401, response.getStatus());

        assertTrue(response.getContentAsString()
                .contains("Session has expired"));

        assertNull(SecurityContextHolder.getContext()
                .getAuthentication());

        verifyNoInteractions(chain, userRepository);
    }

    @Test
    void nullBlacklistServiceAllowsValidAuthentication()
            throws Exception {

        filter = new JwtAuthenticationFilter(
                jwtUtil,
                userRepository,
                objectMapper,
                null
        );

        givenValidClaims();

        User user = new User(
                "Sam",
                "sam@olp.com",
                "hash",
                "student",
                "active"
        );

        user.setId(5);

        when(userRepository.findById(5))
                .thenReturn(Optional.of(user));

        filter.doFilter(request, response, chain);

        assertNotNull(SecurityContextHolder.getContext()
                .getAuthentication());

        assertSame(user, SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal());

        verify(chain).doFilter(request, response);
    }

    @Test
    void nullCacheCreatesDefaultCache() throws Exception {

        filter = new JwtAuthenticationFilter(
                jwtUtil,
                userRepository,
                objectMapper,
                blacklistService,
                null
        );

        givenValidClaims();

        User user = new User(
                "Sam",
                "sam@olp.com",
                "hash",
                "student",
                "active"
        );

        user.setId(5);

        when(userRepository.findById(5))
                .thenReturn(Optional.of(user));

        filter.doFilter(request, response, chain);

        assertNotNull(SecurityContextHolder.getContext()
                .getAuthentication());

        verify(userRepository).findById(5);
        verify(chain).doFilter(request, response);
    }
}
