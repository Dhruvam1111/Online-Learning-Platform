package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import com.olp.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.mock.web.MockMultipartFile;
import org.mockito.ArgumentCaptor;
import java.util.*;
import java.time.*;
import java.sql.ResultSet;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class ExceptionalRefundServiceBatch140Test {

    @Test void partialApprovalSettlesBeforeNotifyingAndSendsApprovedAmount(){
        var payments=mock(PaymentRepository.class);var audit=mock(PaymentAuditService.class);var settlement=mock(RefundService.class);var email=mock(EmailService.class);
        var service=new ExceptionalRefundService(payments,mock(RefundRepository.class),audit,settlement);
        org.springframework.test.util.ReflectionTestUtils.setField(service,"email",email);
        User admin=new User();admin.setId(1);admin.setRole("admin");User student=new User();student.setId(2);student.setName("Learner");student.setEmail("learner@example.test");
        Course course=new Course();course.setTitle("Networks");Payment payment=mock(Payment.class);when(payment.getStudent()).thenReturn(student);when(payment.getCourse()).thenReturn(course);
        when(payments.findByOrderIdForUpdate("order-2")).thenReturn(Optional.of(payment));
        var amount=new java.math.BigDecimal("12.50");var result=Map.<String,Object>of("decision","approved","approvedAmount",amount);
        when(audit.get("exception-order-2")).thenReturn(Map.of("orderId","order-2","amount",new java.math.BigDecimal("20.00")));
        when(audit.get("decision-exception-order-2")).thenReturn(result);
        org.springframework.transaction.support.TransactionSynchronizationManager.initSynchronization();
        try {
            assertEquals(result,service.decide(admin,"exception-order-2","approved","Partial approval",amount));
            ArgumentCaptor<RefundRequest> request=ArgumentCaptor.forClass(RefundRequest.class);verify(settlement).processApprovedException(eq(admin),request.capture());assertEquals(amount,request.getValue().getAmount());assertEquals("order-2",request.getValue().getPaymentId());
            verifyNoInteractions(email);var callbacks=org.springframework.transaction.support.TransactionSynchronizationManager.getSynchronizations();assertEquals(1,callbacks.size());callbacks.get(0).afterCommit();
            verify(email).sendRefundDecisionEmail("learner@example.test","Learner","Networks","order-2","approved","Partial approval",amount);
        } finally {org.springframework.transaction.support.TransactionSynchronizationManager.clearSynchronization();}
    }

}
