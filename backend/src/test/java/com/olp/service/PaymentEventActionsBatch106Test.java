package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class PaymentEventActionsBatch106Test {

    final PaymentRepository payments=mock(PaymentRepository.class);
    final RefundRepository refunds=mock(RefundRepository.class);
    final EmailService email=mock(EmailService.class);
    final PaymentGateway gateway=mock(PaymentGateway.class);
    final PaymentAuditService audit=mock(PaymentAuditService.class);
    final PaymentEventActions service=new PaymentEventActions(payments,refunds,mock(InstructorEarningRepository.class),mock(EnrollmentRepository.class),mock(WalletService.class),email);
    Payment payment(){User u=new User();u.setId(1);u.setName("Student");u.setEmail("student@example.test");Course c=new Course();c.setId(2);c.setTitle("Course");Payment p=new Payment("order-1",u,c,BigDecimal.TEN,"INR");p.setId(3);p.setStatus("expired");return p;}
    @Test void providerReversalMustReturnNonblankId(){Payment p=payment();ReflectionTestUtils.setField(service,"gateway",gateway);when(gateway.reverseLateCapture("order-1",BigDecimal.TEN,"INR")).thenReturn(null," ");assertThrows(IllegalStateException.class,()->service.reverseLateCapture(p));assertThrows(IllegalStateException.class,()->service.reverseLateCapture(p));verifyNoInteractions(payments);verify(refunds,never()).save(any());}
    @Test void reversalPersistsAndAuditsWithoutEmailForBlankAddress(){Payment p=payment();p.getStudent().setEmail(" ");ReflectionTestUtils.setField(service,"gateway",gateway);ReflectionTestUtils.setField(service,"audit",audit);when(gateway.reverseLateCapture("order-1",BigDecimal.TEN,"INR")).thenReturn("refund-1");service.reverseLateCapture(p);assertEquals("refunded",p.getRefundStatus());assertEquals(BigDecimal.TEN,p.getRefundAmount());verify(refunds).save(any(Refund.class));verify(payments).save(p);verify(audit).record(eq("gateway-capture-order-1"),eq("gateway.capture"),anyMap());verify(audit).record(eq("gateway-refund-refund-1"),eq("gateway.refund"),anyMap());verify(audit).record(eq("reversal-order-1"),eq("gateway.reversal"),anyMap());verifyNoInteractions(email);}
    @Test void lateReversalEmailFailureDoesNotUndoRefund(){Payment p=payment();ReflectionTestUtils.setField(service,"gateway",gateway);when(gateway.reverseLateCapture("order-1",BigDecimal.TEN,"INR")).thenReturn("refund-2");doThrow(new IllegalStateException("mail unavailable")).when(email).sendRefundConfirmationEmail(anyString(),anyString(),anyString(),anyString(),anyString(),any(BigDecimal.class),anyString());TransactionSynchronizationManager.initSynchronization();try{service.reverseLateCapture(p);assertEquals(1,TransactionSynchronizationManager.getSynchronizations().size());assertDoesNotThrow(()->TransactionSynchronizationManager.getSynchronizations().get(0).afterCommit());assertEquals("refunded",p.getRefundStatus());verify(email).sendRefundConfirmationEmail(eq("student@example.test"),eq("Student"),eq("Course"),eq("order-1"),eq("refund-2"),eq(BigDecimal.TEN),anyString());}finally{TransactionSynchronizationManager.clearSynchronization();}}
    @Test void providerUsesSettlementQuote(){Payment p=payment();p.getStudent().setEmail(null);PaymentSettlementService settlement=mock(PaymentSettlementService.class);ReflectionTestUtils.setField(service,"settlement",settlement);ReflectionTestUtils.setField(service,"gateway",gateway);when(settlement.forOrder(p)).thenReturn(Map.of("providerAmount",new BigDecimal("2.50"),"providerCurrency","USD"));when(gateway.reverseLateCapture("order-1",new BigDecimal("2.50"),"USD")).thenReturn("reversal");service.reverseLateCapture(p);assertEquals("refunded",p.getRefundStatus());verify(gateway).reverseLateCapture("order-1",new BigDecimal("2.50"),"USD");}

}
