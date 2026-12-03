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

class RefundPolicyBatch79Test {
    @Test void partialRefundDoesNotBlockPayout() {
        Payment p = mock(Payment.class);
        when(p.getRefundStatus()).thenReturn("refunded");
        when(p.getAmount()).thenReturn(new BigDecimal("100"));
        when(p.getRefundAmount()).thenReturn(new BigDecimal("20"));
        assertFalse(RefundPolicy.blocksPayout(p));
        when(p.getRefundAmount()).thenReturn(BigDecimal.ZERO);
        assertTrue(RefundPolicy.blocksPayout(p));
        when(p.getRefundAmount()).thenReturn(new BigDecimal("100"));
        assertTrue(RefundPolicy.blocksPayout(p));
    }
}
