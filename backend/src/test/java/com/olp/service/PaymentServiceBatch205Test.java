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
class PaymentServiceBatch205Test {

    final PaymentRepository repo=mock(PaymentRepository.class);final EmailService emails=mock(EmailService.class);final PaymentService s=new PaymentService(repo,mock(CourseRepository.class),mock(EnrollmentRepository.class),mock(InstructorEarningRepository.class),mock(CouponService.class),emails,mock(InvoiceService.class),mock(UserRepository.class));
    Payment order(String status){User u=new User();u.setId(202);u.setRole("student");u.setEmail("owner@example.test");u.setName("Owner");Course c=new Course();c.setId(203);c.setTitle("Networks");Payment p=new Payment();p.setStudent(u);p.setCourse(c);p.setOrderId("order-202");p.setAmount(java.math.BigDecimal.TEN);p.setStatus(status);when(repo.findByOrderIdForUpdate("order-202")).thenReturn(Optional.of(p));return p;}
    @Test void unexpectedPaymentStateIsNotFailedAgain(){order("processing");assertEquals("processing",s.failPayment("order-202").getStatus());verify(repo,never()).save(any());verifyNoInteractions(emails);}
    @Test void notificationFailureDoesNotUndoFailedPayment(){Payment p=order("created");doThrow(new IllegalStateException("mail offline")).when(emails).sendPaymentFailedEmail(anyString(),anyString(),anyString(),anyString(),anyString());assertEquals("failed",s.failPayment("order-202").getStatus());verify(repo).save(p);}
    @Test void authenticatedNonOwnerCannotConfirmEvenSuccessfulOrder(){Payment p=order("success");User u=new User();u.setId(299);u.setRole("student");u.setEmail("other@example.test");var context=org.springframework.security.core.context.SecurityContextHolder.getContext();var prior=context.getAuthentication();try{context.setAuthentication(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(u,null,List.of()));assertThrows(org.springframework.security.access.AccessDeniedException.class,()->s.confirmPayment("order-202"));context.setAuthentication(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(p.getStudent(),null,List.of()));assertEquals("success",s.confirmPayment("order-202").getStatus());}finally{context.setAuthentication(prior);}verify(repo,never()).save(any());}

}
