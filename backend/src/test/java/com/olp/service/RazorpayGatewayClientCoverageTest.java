package com.olp.service;

import com.olp.dto.BankPayoutRequest;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RazorpayGatewayClientCoverageTest {
    private final RazorpayGatewayClient gateway = new RazorpayGatewayClient();
    @Test void generatesOrderAndRefundReferences() {
        String order = gateway.createGatewayOrder(BigDecimal.TEN,"INR","receipt","course");
        assertTrue(order.matches("OLP-[A-F0-9]{12}"));
        assertTrue(gateway.executeRefund("payment",BigDecimal.TEN,"reason").matches("RFD-[A-F0-9]{12}"));
        assertEquals("olp-qr-payment",gateway.getKeyId());
    }
    @Test void validatesMethodAndBankDetails() {
        for (String method : List.of("card","upi","netbanking","wallet"))
            assertTrue(gateway.createMethodToken(method).matches("simtok_[a-f0-9]{32}"));
        assertThrows(IllegalArgumentException.class, () -> gateway.createMethodToken("cash"));
        assertTrue(gateway.linkBankAccount(new BankPayoutRequest("123456789","HDFC0001234","Test Bank"),"Test").startsWith("sim_bank_"));
        assertThrows(IllegalArgumentException.class, () -> gateway.linkBankAccount(new BankPayoutRequest("1","HDFC0001234","Test Bank"),"Test"));
    }
    @Test void payoutValidationAndIdempotency() {
        String a = gateway.transferPayout("sim_bank_x",BigDecimal.TEN,"INR","key");
        assertTrue(a.startsWith("IMPS-SIM-"));
        assertEquals(a,gateway.transferPayout("sim_upi_x",BigDecimal.TEN,"INR","key"));
        assertNotEquals(a,gateway.transferPayout("sim_bank_x",BigDecimal.ZERO,"INR","different"));
        assertThrows(IllegalArgumentException.class, () -> gateway.transferPayout(null,BigDecimal.TEN,"INR","key"));
        assertThrows(IllegalArgumentException.class, () -> gateway.transferPayout("bad",BigDecimal.TEN,"INR","key"));
        assertThrows(IllegalArgumentException.class, () -> gateway.transferPayout("sim_bank_x",null,"INR","key"));
        assertThrows(IllegalArgumentException.class, () -> gateway.transferPayout("sim_bank_x",BigDecimal.ONE.negate(),"INR","key"));
        assertThrows(IllegalArgumentException.class, () -> gateway.transferPayout("sim_bank_x",BigDecimal.TEN,"USD","key"));
    }
    @Test void reportsUseOptionalJournalAndLateRefundIsStable() {
        assertTrue(gateway.captureReports().isEmpty()); assertTrue(gateway.refundReports().isEmpty());
        PaymentAuditService journal = mock(PaymentAuditService.class);
        List<Map<String,Object>> reports = List.of(Map.of("id","test"));
        when(journal.list("gateway.capture")).thenReturn(reports);
        when(journal.list("gateway.refund")).thenReturn(reports);
        ReflectionTestUtils.setField(gateway,"journal",journal);
        assertEquals(reports,gateway.captureReports()); assertEquals(reports,gateway.refundReports());
        String refund = gateway.reverseLateCapture("order",BigDecimal.TEN,"INR");
        assertTrue(refund.startsWith("RFD-LATE-"));
        assertEquals(refund,gateway.reverseLateCapture("order",BigDecimal.TEN,"INR"));
    }
}
