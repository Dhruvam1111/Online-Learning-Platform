package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.service.*;
import com.olp.exception.*;
import com.olp.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.context.ApplicationEventPublisher;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class RefundServiceBatch99Test {

    final RefundRepository refunds=mock(RefundRepository.class);
    final RefundService service=new RefundService(mock(PaymentRepository.class),refunds,mock(EnrollmentRepository.class),mock(PaymentGateway.class));
    @Test void historyRejectsNonAdministrators(){User u=new User();u.setRole("student");assertThrows(AccessDeniedException.class,()->service.getAllRefunds(u));assertThrows(AccessDeniedException.class,()->service.getAllRefunds(null));verifyNoInteractions(refunds);}
    @Test void historyMapsRefundPaymentAndCourse(){User u=new User();u.setRole("ADMIN");Course c=new Course();c.setId(11);c.setTitle("Networks");Payment p=new Payment();p.setCourse(c);p.setPaymentId("pay-1");p.setOrderId("order-1");Refund r=new Refund(p,"refund-1",new BigDecimal("50.00"),"processed","Requested");when(refunds.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(r));List<RefundResponse> list=service.getAllRefunds(u);assertEquals(1,list.size());RefundResponse result=list.get(0);assertEquals("refund-1",result.getRefundId());assertEquals("pay-1",result.getPaymentId());assertEquals("order-1",result.getOrderId());assertEquals(11,result.getCourseId());assertEquals("Networks",result.getCourseTitle());assertEquals(new BigDecimal("50.00"),result.getAmount());assertTrue(result.isEnrollmentRevoked());}
    @Test void legacyEmailConstructorSupportsEmptyHistory(){RefundService legacy=new RefundService(mock(PaymentRepository.class),refunds,mock(EnrollmentRepository.class),mock(PaymentGateway.class),mock(EmailService.class));User u=new User();u.setRole("admin");assertTrue(legacy.getAllRefunds(u).isEmpty());}

}
