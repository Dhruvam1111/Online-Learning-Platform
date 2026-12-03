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

class ExceptionalRefundServiceBatch61To62Test {
    private final PaymentRepository payments=mock(PaymentRepository.class);
    private final RefundRepository refunds=mock(RefundRepository.class);
    private final PaymentAuditService audit=mock(PaymentAuditService.class);
    private final RefundService settlement=mock(RefundService.class);
    private final ExceptionalRefundService service=new ExceptionalRefundService(payments,refunds,audit,settlement);
    private User user(String role) { User u=new User(); u.setId(1); u.setRole(role); return u; }
    @Test void anonymousSubmissionAndRequestRejected() {
        assertThrows(AccessDeniedException.class,()->service.submit(null,new RefundRequest()));
        assertThrows(AccessDeniedException.class,()->service.request(null,new RefundRequest()));
        verifyNoInteractions(payments);
    }
    @Test void lookupFallsBackToOrderReference() {
        User admin=user("admin"); Payment p=mock(Payment.class);
        RefundRequest request=new RefundRequest("order",BigDecimal.ONE,"Reason");
        when(payments.findByPaymentIdForUpdate("order")).thenReturn(Optional.empty());
        when(payments.findByOrderIdForUpdate("order")).thenReturn(Optional.of(p));
        when(p.getCreatedAt()).thenReturn(LocalDateTime.now().minusDays(1));
        RefundResponse expected=mock(RefundResponse.class);
        when(settlement.processRefund(admin,request)).thenReturn(expected);
        assertSame(expected,service.submit(admin,request));
        verify(settlement).processRefund(admin,request);
    }
    @Test void missingOrderAndMissingDateRejected() {
        User admin=user("admin"); RefundRequest req=new RefundRequest("order",BigDecimal.ONE,"Reason");
        when(payments.findByOrderIdForUpdate("order")).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class,()->service.request(admin,req));
        when(payments.findByPaymentIdForUpdate("order")).thenReturn(Optional.of(mock(Payment.class)));
        assertThrows(IllegalStateException.class,()->service.submit(admin,req));
        verifyNoInteractions(settlement);
    }
    @Test void invalidQueueAndAnonymousListRejected() {
        User admin=user("admin");
        assertThrows(AccessDeniedException.class,()->service.queue(user("student"),"pending",null,0,10));
        assertThrows(AccessDeniedException.class,()->service.list(null));
        assertThrows(IllegalArgumentException.class,()->service.queue(admin,"invalid",null,0,10));
        assertThrows(IllegalArgumentException.class,()->service.queue(admin,"pending",null,Integer.MAX_VALUE,2));
        verifyNoInteractions(audit);
    }
    @Test void queueNormalizesSearch() {
        service.queue(user("admin"),"pending",null,0,10);
        service.queue(user("admin"),"history"," text ",0,10);
        verify(audit).refundQueue("pending","",0,10);
        verify(audit).refundQueue("history","text",0,10);
    }
    @Test void invalidDecisionAndIdentifierRejected() {
        User admin=user("admin");
        assertThrows(IllegalArgumentException.class,()->service.decide(admin,"exception-1",null,"Reason"));
        assertThrows(IllegalArgumentException.class,()->service.decide(admin,null,"approved","Reason"));
        assertThrows(IllegalArgumentException.class,()->service.decide(admin,"order-1","rejected","Reason"));
        verifyNoInteractions(audit,payments,settlement);
    }
}
