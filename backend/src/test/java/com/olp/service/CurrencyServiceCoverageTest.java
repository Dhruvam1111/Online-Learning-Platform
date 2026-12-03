package com.olp.service;
import com.olp.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class CurrencyServiceCoverageTest {
    CurrencyService service=new CurrencyService();
    PaymentAuditService audit=mock(PaymentAuditService.class);
    @Test void defaultsAndConversion() {
        assertEquals("INR",service.getSupportedCurrencies().get("baseCurrency"));
        assertEquals(new BigDecimal("2.00"),service.convertFromInr(new BigDecimal("169"),"usd").get("convertedAmount"));
        assertEquals(new BigDecimal("0.00"),service.convertFromInr(BigDecimal.ZERO,"INR").get("convertedAmount"));
        assertThrows(IllegalArgumentException.class,()->service.convertFromInr(null,"USD"));
        assertThrows(IllegalArgumentException.class,()->service.convertFromInr(BigDecimal.ONE.negate(),"USD"));
        assertThrows(IllegalArgumentException.class,()->service.convertFromInr(BigDecimal.ONE,null));
        assertThrows(IllegalArgumentException.class,()->service.convertFromInr(BigDecimal.ONE,"XYZ"));
    }
    @Test void auditRatesOverrideDefaults() {
        ReflectionTestUtils.setField(service,"audit",audit);
        when(audit.list("currency.rate")).thenReturn(List.of(Map.of("currency","USD","rate","80","recordedAt","2026-11-02")));
        assertEquals("2026-11-02",service.getSupportedCurrencies().get("lastRefreshedAt"));
        assertEquals(new BigDecimal("2.00"),service.convertFromInr(new BigDecimal("160"),"USD").get("convertedAmount"));
    }
    @Test void updatesRequireAdminAndValidForeignRate() {
        ReflectionTestUtils.setField(service,"audit",audit);
        User admin=new User(); admin.setId(1); admin.setRole("ADMIN");
        User student=new User(); student.setRole("student");
        assertThrows(AccessDeniedException.class,()->service.updateRate(null,"USD",BigDecimal.ONE));
        assertThrows(AccessDeniedException.class,()->service.updateRate(student,"USD",BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class,()->service.updateRate(admin,null,BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class,()->service.updateRate(admin,"INR",BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class,()->service.updateRate(admin,"USD",null));
        assertThrows(IllegalArgumentException.class,()->service.updateRate(admin,"USD",BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class,()->service.updateRate(admin,"USD",new BigDecimal("1000001")));
        assertThrows(IllegalArgumentException.class,()->service.updateRate(admin,"USD",new BigDecimal("1.0000001")));
        when(audit.list("currency.rate")).thenReturn(List.of());
        assertEquals("simulation",service.updateRate(admin,"usd",new BigDecimal("80")).get("mode"));
        verify(audit).record(startsWith("fx-"),eq("currency.rate"),eq(Map.of("currency","USD","rate",new BigDecimal("80"),"actorId",1)));
    }
}
