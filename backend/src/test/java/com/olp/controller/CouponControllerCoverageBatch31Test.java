package com.olp.controller;

import com.olp.dto.*;
import com.olp.dto.StudentExamDtos.*;
import com.olp.dto.PaymentSimulationDtos.*;
import com.olp.entity.User;
import com.olp.entity.Coupon;
import com.olp.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.mock.web.MockMultipartFile;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CouponControllerCoverageBatch31Test {
    private final CouponService service = mock(CouponService.class);
    private final CouponController controller = new CouponController(service);
    private final User user = mock(User.class);

    @Test void listsAllCoupons() {
        var coupons = List.of(mock(Coupon.class));
        when(service.getAllCoupons(user)).thenReturn(coupons);
        assertSame(coupons, controller.getAllCoupons(user).getBody());
    }
    @Test void createsCoupon() {
        var input = mock(Coupon.class);
        var expected = mock(Coupon.class);
        when(service.createCoupon(user, input)).thenReturn(expected);
        assertSame(expected, controller.createCoupon(user, input).getBody());
    }
    @Test void togglesCoupon() {
        var expected = mock(Coupon.class);
        when(service.toggleCouponStatus(user, 7)).thenReturn(expected);
        assertSame(expected, controller.toggleCoupon(user, 7).getBody());
    }
    @Test void appliesDefaultAmount() {
        Map<String,Object> expected = Map.of("discount", 25);
        when(service.validateAndApply("SAVE", new BigDecimal("499"), user)).thenReturn(expected);
        assertSame(expected, controller.applyCoupon(user, Map.of("code", "SAVE")).getBody());
    }

}
