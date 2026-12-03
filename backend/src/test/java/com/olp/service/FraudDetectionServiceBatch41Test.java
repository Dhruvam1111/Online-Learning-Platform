package com.olp.service;

import com.olp.entity.*;
import com.olp.repository.*;
import org.junit.jupiter.api.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class FraudDetectionServiceBatch41Test {
    private final PaymentRepository repo = mock(PaymentRepository.class);
    private final FraudDetectionService service = new FraudDetectionService(repo);
    private User student(LocalDateTime created) {
        User u = mock(User.class); when(u.getId()).thenReturn(7); when(u.getCreatedAt()).thenReturn(created); return u;
    }
    @Test void nullHistoryAndAmountProduceBaseline() {
        when(repo.findByStudentIdOrderByCreatedAtDesc(7)).thenReturn(null);
        var result = service.evaluateRisk(student(null), null);
        assertEquals(5, result.getScore()); assertEquals("LOW", result.getLevel()); assertTrue(result.getFlaggedFactors().isEmpty());
    }
    @Test void olderAccountAndOldFailuresProduceMediumRisk() {
        Payment p = mock(Payment.class); when(p.getCreatedAt()).thenReturn(LocalDateTime.now().minusDays(1)); when(p.getStatus()).thenReturn("FAILED");
        when(repo.findByStudentIdOrderByCreatedAtDesc(7)).thenReturn(List.of(p,p));
        var result = service.evaluateRisk(student(LocalDateTime.now().minusDays(2)), new BigDecimal("5000"));
        assertEquals(35, result.getScore()); assertEquals("MEDIUM", result.getLevel()); assertEquals(1, result.getFlaggedFactors().size());
    }
    @Test void newAccountAddsTenPoints() {
        var result = service.evaluateRisk(student(LocalDateTime.now().minusHours(1)), BigDecimal.TEN);
        assertEquals(15, result.getScore()); assertEquals("LOW", result.getLevel());
        assertTrue(result.getFlaggedFactors().get(0).contains("24 hours"));
    }

}
