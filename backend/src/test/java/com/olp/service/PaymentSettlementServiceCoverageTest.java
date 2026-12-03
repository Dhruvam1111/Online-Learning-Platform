package com.olp.service;
import com.olp.entity.Payment;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class PaymentSettlementServiceCoverageTest {
    PaymentAuditService audit=mock(PaymentAuditService.class);
    PaymentSettlementService service=new PaymentSettlementService(new CurrencyService(),audit);
    static BigDecimal m(String x){return new BigDecimal(x);}
    Payment payment(String amount){Payment p=new Payment();p.setOrderId("order");p.setAmount(m(amount));return p;}
    @Test void quotesInrAndForeignCurrencyWithRounding(){
        var inr=service.quote(m("100"),null);assertEquals("INR",inr.get("providerCurrency"));assertEquals(m("100.00"),inr.get("providerAmount"));
        var usd=service.quote(m("100")," usd ");assertEquals("USD",usd.get("providerCurrency"));assertEquals(m("1.18"),usd.get("providerAmount"));assertEquals(m("-0.2900"),usd.get("fxRoundingInr"));
        assertThrows(IllegalArgumentException.class,()->service.quote(m("0.01"),"USD"));
        assertEquals(m("0.00"),service.quote(BigDecimal.ZERO,"USD").get("providerAmount"));
    }
    @Test void recordsQuoteWithoutMutatingOriginal(){
        var quote=service.quote(m("169"),"USD");service.record("order",quote);
        Map<String,Object> expected=new LinkedHashMap<>(quote);expected.put("orderId","order");
        verify(audit).record("settlement-order","order.settlement",expected);assertFalse(quote.containsKey("orderId"));
    }
    @Test void legacyOrdersAndRefunds(){
        Payment p=payment("100");assertEquals("INR",service.forOrder(p).get("providerCurrency"));
        assertEquals(m("25.00"),service.refundProviderAmount(p,m("25")));
        assertEquals(BigDecimal.ZERO,service.refundProviderAmount(payment("0"),BigDecimal.ZERO));
        assertEquals("processed",service.refundRecord(p,"refund",m("25")).get("status"));
    }
    @Test void foreignRefundUsesOriginalRateAndCapsAmount(){
        Payment p=payment("169");when(audit.exists("settlement-order")).thenReturn(true);
        when(audit.get("settlement-order")).thenReturn(Map.of("providerCurrency","USD","providerAmount",m("2.00")));
        assertEquals(m("1.00"),service.refundProviderAmount(p,m("84.50")));
        assertEquals(m("2.00"),service.refundProviderAmount(p,m("200")));
        var r=service.refundRecord(p,"refund",m("84.50"));assertEquals("USD",r.get("providerCurrency"));assertEquals(m("1.00"),r.get("providerAmount"));
    }
}
