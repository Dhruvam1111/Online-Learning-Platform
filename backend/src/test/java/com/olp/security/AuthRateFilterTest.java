
package com.olp.security;

import jakarta.servlet.FilterChain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class AuthRateFilterTest {

    private StringRedisTemplate redis;
    private AuthRateFilter filter;
    private FilterChain chain;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;

    @BeforeEach
    void setUp() {
        redis = mock(StringRedisTemplate.class);
        filter = new AuthRateFilter(redis);
        chain = mock(FilterChain.class);

        request = new MockHttpServletRequest();
        request.setMethod("POST");
        request.setRequestURI(
                "/api/auth/password-reset/send-otp"
        );
        request.setRemoteAddr("127.0.0.1");

        response = new MockHttpServletResponse();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/api/auth/student-phone/send-otp",
            "/api/auth/password-reset/send-mobile-otp",
            "/api/auth/password-reset/reset-mobile",
            "/api/auth/otp/send",
            "/api/auth/register/send-otp",
            "/api/auth/password-reset/send-otp",
            "/api/auth/password-reset/reset"
    })
    void otpPostRoutesMustBeFiltered(String path) {
        request.setRequestURI(path);

        assertFalse(filter.shouldNotFilter(request));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/api/auth/login",
            "/api/auth/register",
            "/api/auth/register/student",
            "/api/student/send-otp",
            "/api/courses"
    })
    void unrelatedRoutesMustNotBeFiltered(String path) {
        request.setRequestURI(path);

        assertTrue(filter.shouldNotFilter(request));
    }

    @Test
    void getRequestMustNotBeFiltered() {
        request.setMethod("GET");

        assertTrue(filter.shouldNotFilter(request));
    }

    @Test
    void contextPathIsRemovedBeforeMatching() {
        request.setContextPath("/olp");
        request.setRequestURI(
                "/olp/api/auth/password-reset/send-otp"
        );

        assertFalse(filter.shouldNotFilter(request));
    }

    private void mockCount(String ip, Long count) {
        when(redis.execute(
                org.mockito.ArgumentMatchers
                        .<RedisScript<Long>>any(),
                eq(List.of("olp:auth:attempts:" + ip))
        )).thenReturn(count);
    }

    @Test
    void firstAttemptIsAllowed() throws Exception {
        mockCount("127.0.0.1", 1L);

        filter.doFilterInternal(request, response, chain);

        verify(chain).doFilter(request, response);
        assertEquals(200, response.getStatus());
    }

    @Test
    void thirtiethAttemptIsAllowed() throws Exception {
        mockCount("127.0.0.1", 30L);

        filter.doFilterInternal(request, response, chain);

        verify(chain).doFilter(request, response);
        assertEquals(200, response.getStatus());
    }

    @Test
    void thirtyFirstAttemptIsBlocked() throws Exception {
        mockCount("127.0.0.1", 31L);

        filter.doFilterInternal(request, response, chain);

        assertEquals(429, response.getStatus());
        assertEquals("60",
                response.getHeader("Retry-After"));

        assertEquals(
                "Too many attempts. Try again in a minute.",
                response.getErrorMessage()
        );

        verifyNoInteractions(chain);
    }

    @Test
    void nullRedisCountIsBlocked() throws Exception {
        mockCount("127.0.0.1", null);

        filter.doFilterInternal(request, response, chain);

        assertEquals(429, response.getStatus());
        assertEquals("60",
                response.getHeader("Retry-After"));

        verifyNoInteractions(chain);
    }

    @Test
    void trustedProxyUsesForwardedIp() throws Exception {
        ReflectionTestUtils.setField(
                filter, "trustedProxy", "127.0.0.1"
        );

        request.addHeader(
                "X-Real-IP", "192.168.1.10"
        );

        mockCount("192.168.1.10", 1L);

        filter.doFilterInternal(request, response, chain);

        verify(redis).execute(
                org.mockito.ArgumentMatchers
                        .<RedisScript<Long>>any(),
                eq(List.of(
                        "olp:auth:attempts:192.168.1.10"
                ))
        );

        verify(chain).doFilter(request, response);
    }

    @Test
    void untrustedProxyIgnoresForwardedIp()
            throws Exception {

        ReflectionTestUtils.setField(
                filter, "trustedProxy", "10.0.0.1"
        );

        request.addHeader(
                "X-Real-IP", "192.168.1.10"
        );

        mockCount("127.0.0.1", 1L);

        filter.doFilterInternal(request, response, chain);

        verify(redis).execute(
                org.mockito.ArgumentMatchers
                        .<RedisScript<Long>>any(),
                eq(List.of(
                        "olp:auth:attempts:127.0.0.1"
                ))
        );

        verify(chain).doFilter(request, response);
    }

    @Test
    void trustedProxyWithoutForwardedIp()
            throws Exception {

        ReflectionTestUtils.setField(
                filter, "trustedProxy", "127.0.0.1"
        );

        mockCount("127.0.0.1", 1L);

        filter.doFilterInternal(request, response, chain);

        verify(redis).execute(
                org.mockito.ArgumentMatchers
                        .<RedisScript<Long>>any(),
                eq(List.of(
                        "olp:auth:attempts:127.0.0.1"
                ))
        );

        verify(chain).doFilter(request, response);
    }

    @Test
    void trustedProxyWithInvalidForwardedIp()
            throws Exception {

        ReflectionTestUtils.setField(
                filter, "trustedProxy", "127.0.0.1"
        );

        request.addHeader(
                "X-Real-IP", "invalid-address"
        );

        mockCount("127.0.0.1", 1L);

        filter.doFilterInternal(request, response, chain);

        verify(redis).execute(
                org.mockito.ArgumentMatchers
                        .<RedisScript<Long>>any(),
                eq(List.of(
                        "olp:auth:attempts:127.0.0.1"
                ))
        );

        verify(chain).doFilter(request, response);
    }

    @Test
    void blankTrustedProxyIgnoresForwardedIp()
            throws Exception {

        request.addHeader(
                "X-Real-IP", "192.168.1.10"
        );

        mockCount("127.0.0.1", 1L);

        filter.doFilterInternal(request, response, chain);

        verify(redis).execute(
                org.mockito.ArgumentMatchers
                        .<RedisScript<Long>>any(),
                eq(List.of(
                        "olp:auth:attempts:127.0.0.1"
                ))
        );

        verify(chain).doFilter(request, response);
    }
}
