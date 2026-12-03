package com.olp.service;

import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.exception.*;
import com.olp.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CouponServiceBatch61To62Test {
    private final CouponRepository coupons = mock(CouponRepository.class);
    private final CouponUsageRepository usage = mock(CouponUsageRepository.class);
    private final CouponService service = new CouponService(coupons, usage);
    private User admin() { User u = new User(); u.setId(1); u.setRole("admin"); return u; }
    private Coupon valid() { return new Coupon("SAVE", BigDecimal.TEN, null, BigDecimal.ZERO, LocalDateTime.now().plusDays(3), 5); }

    @Test void unlimitedCouponAndNoMinimum() {
        Coupon c = valid(); c.setUsageLimit(null); c.setMinOrderAmount(null);
        when(coupons.findByCodeIgnoreCase("SAVE")).thenReturn(Optional.of(c));
        assertEquals(0, new BigDecimal("90").compareTo((BigDecimal)service.validateAndApply("SAVE", new BigDecimal("100"), null).get("finalPayableAmount")));
    }
    @Test void redemptionMissingOrExhausted() {
        when(coupons.findByCodeForUpdate("SAVE")).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.recordRedemption("SAVE", BigDecimal.ONE, "order", admin()));
        Coupon c = valid(); c.setTimesUsed(5);
        when(coupons.findByCodeForUpdate("SAVE")).thenReturn(Optional.of(c));
        assertThrows(IllegalArgumentException.class, () -> service.recordRedemption("SAVE", BigDecimal.ONE, "order", admin()));
        verifyNoInteractions(usage);
    }
    @Test void fixedDiscountCreationNormalizesCodeAndPercentage() {
        Coupon c = valid(); c.setCode("save_1"); c.setFixedDiscountAmount(new BigDecimal("12.50"));
        when(coupons.save(c)).thenReturn(c);
        assertSame(c, service.createCoupon(admin(), c));
        assertEquals("SAVE_1", c.getCode()); assertEquals(BigDecimal.ZERO,c.getDiscountPercentage());
        assertEquals(0, c.getTimesUsed());
    }
    @Test void invalidFixedAmountsAndCodeRejected() {
        Coupon c=valid(); c.setFixedDiscountAmount(BigDecimal.ZERO);
        assertThrows(IllegalArgumentException.class, () -> service.createCoupon(admin(),c));
        c.setFixedDiscountAmount(new BigDecimal("1.001"));
        assertThrows(IllegalArgumentException.class, () -> service.createCoupon(admin(),c));
        c.setCode(null);
        assertThrows(IllegalArgumentException.class, () -> service.createCoupon(admin(),c));
        verify(coupons, never()).save(any());
    }
    @Test void invalidPercentageAndLimitsRejected() {
        Coupon c=valid(); c.setDiscountPercentage(null);
        assertThrows(IllegalArgumentException.class, () -> service.createCoupon(admin(),c));
        c.setDiscountPercentage(new BigDecimal("101"));
        assertThrows(IllegalArgumentException.class, () -> service.createCoupon(admin(),c));
        c.setDiscountPercentage(BigDecimal.TEN); c.setUsageLimit(null);
        assertThrows(IllegalArgumentException.class, () -> service.createCoupon(admin(),c));
        c.setUsageLimit(0);
        assertThrows(IllegalArgumentException.class, () -> service.createCoupon(admin(),c));
        c.setUsageLimit(5); c.setMaxDiscountAmount(BigDecimal.ONE.negate());
        assertThrows(IllegalArgumentException.class, () -> service.createCoupon(admin(),c));
    }
    @Test void activeListAndAnonymousAdminOperations() {
        Coupon c=valid(); when(coupons.findByIsActiveTrue()).thenReturn(List.of(c));
        assertEquals(List.of(c),service.getActiveCoupons());
        assertThrows(AccessDeniedException.class, () -> service.getAllCoupons(null));
        assertThrows(AccessDeniedException.class, () -> service.toggleCouponStatus(null,1));
    }
}
