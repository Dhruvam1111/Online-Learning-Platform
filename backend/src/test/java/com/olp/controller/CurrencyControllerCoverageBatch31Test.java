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

class CurrencyControllerCoverageBatch31Test {
    private final CurrencyService service = mock(CurrencyService.class);
    private final CurrencyController controller = new CurrencyController(service);
    private final User user = mock(User.class);

    @Test void listsRates() {
        Map<String,Object> expected = Map.of("USD", new BigDecimal("0.012"));
        when(service.getSupportedCurrencies()).thenReturn(expected);
        assertSame(expected, controller.getRates().getBody());
    }
    @Test void nullPayloadUsesDefaults() {
        Map<String,Object> expected = Map.of("currency", "USD");
        when(service.convertFromInr(BigDecimal.valueOf(499), "USD")).thenReturn(expected);
        assertSame(expected, controller.convertCurrency(null).getBody());
        assertSame(expected, controller.convertCurrency(Map.of()).getBody());
        verify(service, times(2)).convertFromInr(BigDecimal.valueOf(499), "USD");
    }
    @Test void parsesAndTrimsAmountAndCurrency() {
        Map<String,Object> expected = Map.of("currency", "EUR");
        when(service.convertFromInr(new BigDecimal("100.50"), "EUR")).thenReturn(expected);
        assertSame(expected, controller.convertCurrency(Map.of("amount", " 100.50 ", "targetCurrency", " EUR ")).getBody());
    }
    @Test void invalidAmountIsRejected() {
        assertEquals("Invalid amount format for currency conversion", assertThrows(IllegalArgumentException.class, () -> controller.convertCurrency(Map.of("amount", "bad"))).getMessage());
        verifyNoInteractions(service);
    }
    @Test void missingRateRequestIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> controller.updateRate(user, null));
        verifyNoInteractions(service);
    }
    @Test void updatesRate() {
        var rate = new BigDecimal("0.012");
        Map<String,Object> expected = Map.of("updated", true);
        when(service.updateRate(user, "USD", rate)).thenReturn(expected);
        assertSame(expected, controller.updateRate(user, new CurrencyRateUpdateRequest("USD", rate)));
    }

}
