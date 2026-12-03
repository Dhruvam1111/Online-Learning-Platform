package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.*;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentAccessBatch79Test {
    @Test void bareAdminAuthorityCanAccessOrder() {
        PaymentRepository repo = mock(PaymentRepository.class);
        Payment payment = mock(Payment.class);
        User student = mock(User.class);
        when(payment.getStudent()).thenReturn(student);
        when(repo.findByOrderId("order")).thenReturn(Optional.of(payment));
        Authentication auth = new UsernamePasswordAuthenticationToken("admin", "", List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("admin")));
        assertTrue(new PaymentAccess(repo).owns(auth, "order"));
    }
    @Test void principalWithoutIdOrEmailCannotClaimOrder() {
        PaymentRepository repo = mock(PaymentRepository.class);
        Payment payment = mock(Payment.class);
        User student = mock(User.class);
        User principal = mock(User.class);
        when(student.getId()).thenReturn(7);
        when(payment.getStudent()).thenReturn(student);
        when(repo.findByOrderId("order")).thenReturn(Optional.of(payment));
        Authentication auth = mock(Authentication.class);
        when(auth.getAuthorities()).thenReturn(Collections.emptyList());
        when(auth.getPrincipal()).thenReturn(principal);
        assertFalse(new PaymentAccess(repo).owns(auth, "order"));
        when(auth.getName()).thenReturn("someone@example.test");
        assertFalse(new PaymentAccess(repo).owns(auth, "order"));
        when(principal.getEmail()).thenReturn("someone@example.test");
        assertFalse(new PaymentAccess(repo).owns(auth, "order"));
    }
}
