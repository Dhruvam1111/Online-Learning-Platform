package com.olp.controller;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import com.olp.entity.Coupon;
import com.olp.service.CouponService;
import java.util.List;
import static org.mockito.Mockito.*;

class CouponControllerBatch68Test {
    @Test
    void activeCouponsReturnsServiceList() {
        CouponService service = mock(CouponService.class);
        List<Coupon> expected = List.of(new Coupon());
        when(service.getActiveCoupons()).thenReturn(expected);
        var result = new CouponController(service).getActiveCoupons();
        assertEquals(200, result.getStatusCode().value());
        assertSame(expected, result.getBody());
        verify(service).getActiveCoupons();
    }
}
