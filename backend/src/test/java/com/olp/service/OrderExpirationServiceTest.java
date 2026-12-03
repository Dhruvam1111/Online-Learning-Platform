package com.olp.service;

import com.olp.entity.Payment;
import com.olp.entity.User;
import com.olp.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class OrderExpirationServiceTest {
    private PaymentRepository payments;
    private WalletService wallet;
    private OrderExpirationService service;
    @BeforeEach void setup() {
        payments=mock(PaymentRepository.class); wallet=mock(WalletService.class);
        service=new OrderExpirationService(payments,wallet);
    }
    private Payment payment(String order,String status,BigDecimal amount) {
        Payment p=new Payment(); p.setOrderId(order); p.setStatus(status); p.setWalletAmountUsed(amount);
        User student=new User(); student.setId(1); p.setStudent(student); return p;
    }
    @Test void noStaleOrdersReturnsZero() {
        when(payments.findExpiredOrderIds(any(LocalDateTime.class))).thenReturn(List.of());
        assertEquals(0,service.expireStaleOrders()); verifyNoInteractions(wallet);
        verify(payments,never()).save(any(Payment.class));
    }
    @Test void missingAndAlreadyCompletedOrdersAreSkipped() {
        when(payments.findExpiredOrderIds(any(LocalDateTime.class))).thenReturn(List.of("missing","complete"));
        when(payments.findByOrderIdForUpdate("missing")).thenReturn(Optional.empty());
        Payment p=payment("complete","success",BigDecimal.TEN);
        when(payments.findByOrderIdForUpdate("complete")).thenReturn(Optional.of(p));
        assertEquals(0,service.expireStaleOrders()); assertEquals("success",p.getStatus());
        verify(payments,never()).save(any(Payment.class)); verifyNoInteractions(wallet);
    }
    @Test void restoresOnlyPositiveWalletAmountsAndExpiresCreatedOrders() {
        Payment positive=payment("positive","created",BigDecimal.TEN);
        Payment zero=payment("zero","created",BigDecimal.ZERO);
        Payment absent=payment("absent","created",null);
        when(payments.findExpiredOrderIds(any(LocalDateTime.class))).thenReturn(List.of("positive","zero","absent"));
        for(Payment p:List.of(positive,zero,absent)) when(payments.findByOrderIdForUpdate(p.getOrderId())).thenReturn(Optional.of(p));
        assertEquals(3,service.expireStaleOrders());
        for(Payment p:List.of(positive,zero,absent)) {
            assertEquals("expired",p.getStatus()); assertEquals(BigDecimal.ZERO,p.getWalletAmountUsed());
            assertTrue(p.getFailureReason().contains("timed out")); verify(payments).save(p);
        }
        verify(wallet).creditWallet(positive.getStudent(),BigDecimal.TEN,"Auto-refund from expired checkout order positive");
        verifyNoMoreInteractions(wallet);
    }
}
