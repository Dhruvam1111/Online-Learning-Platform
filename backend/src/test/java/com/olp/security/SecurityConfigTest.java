
package com.olp.security;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.olp.repository.UserRepository;
import com.olp.service.TokenBlacklistService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringJUnitConfig(classes = {
        SecurityConfig.class,
        SecurityConfigTest.TestConfig.class
})
@WebAppConfiguration
class SecurityConfigTest {

    @Configuration
    @EnableWebMvc
    static class TestConfig {

        @Bean
        TraceIdFilter traceIdFilter() {
            return new TraceIdFilter();
        }

        @Bean
        JwtAuthenticationFilter jwtAuthenticationFilter() {
            return new JwtAuthenticationFilter(
                    mock(JwtUtil.class),
                    mock(UserRepository.class),
                    new ObjectMapper(),
                    mock(TokenBlacklistService.class)
            );
        }

        @Bean
        CustomAccessDeniedHandler customAccessDeniedHandler() {
            return new CustomAccessDeniedHandler();
        }

        @Bean
        CustomAuthenticationEntryPoint customAuthenticationEntryPoint() {
            return new CustomAuthenticationEntryPoint();
        }
    }

    @Autowired
    private SecurityConfig securityConfig;

    @Autowired
    private SecurityFilterChain securityFilterChain;

    @Test
    void securityFilterChainIsCreated() {
        assertNotNull(securityFilterChain);
        assertFalse(securityFilterChain.getFilters().isEmpty());

        assertTrue(securityFilterChain.getFilters().stream()
                .anyMatch(filter -> filter instanceof TraceIdFilter));

        assertTrue(securityFilterChain.getFilters().stream()
                .anyMatch(filter ->
                        filter instanceof JwtAuthenticationFilter));
    }

    @Test
    void passwordEncoderEncodesAndMatchesPassword() {
        PasswordEncoder encoder = securityConfig.passwordEncoder();

        String encoded = encoder.encode("TestPassword123");

        assertNotNull(encoded);
        assertNotEquals("TestPassword123", encoded);
        assertTrue(encoder.matches("TestPassword123", encoded));
        assertFalse(encoder.matches("WrongPassword", encoded));
    }

    private SecurityConfig newConfig(String origins) {

        SecurityConfig config = new SecurityConfig(
                new TraceIdFilter(),
                mock(JwtAuthenticationFilter.class),
                new CustomAccessDeniedHandler(),
                new CustomAuthenticationEntryPoint()
        );

        ReflectionTestUtils.setField(
                config, "allowedOrigins", origins
        );

        return config;
    }

    private CorsConfiguration getCorsConfig(SecurityConfig config) {

        MockHttpServletRequest request =
                new MockHttpServletRequest("GET", "/api/courses");

        return config.corsConfigurationSource()
                .getCorsConfiguration(request);
    }

    @Test
    void corsConfigurationHandlesNullOrigins() {

        CorsConfiguration cors = getCorsConfig(newConfig(null));

        assertNotNull(cors);

        assertEquals(
                List.of("http://localhost:*", "http://127.0.0.1:*"),
                cors.getAllowedOriginPatterns()
        );

        assertEquals(Boolean.TRUE, cors.getAllowCredentials());
        assertEquals(List.of("*"), cors.getAllowedHeaders());

        assertEquals(
                List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"),
                cors.getAllowedMethods()
        );

        assertEquals(
                List.of("Content-Disposition"),
                cors.getExposedHeaders()
        );
    }

    @Test
    void corsConfigurationHandlesBlankOrigins() {

        CorsConfiguration cors = getCorsConfig(newConfig("   "));

        assertNotNull(cors);
        assertEquals(2, cors.getAllowedOriginPatterns().size());
    }

    @Test
    void corsConfigurationHandlesMultipleOrigins() {

        CorsConfiguration cors = getCorsConfig(
                newConfig(
                        "https://example.com, , https://app.example.com"
                )
        );

        assertNotNull(cors);

        assertEquals(
                List.of(
                        "http://localhost:*",
                        "http://127.0.0.1:*",
                        "https://example.com",
                        "https://app.example.com"
                ),
                cors.getAllowedOriginPatterns()
        );
    }
}
