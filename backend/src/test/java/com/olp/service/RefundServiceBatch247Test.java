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
class RefundServiceBatch247Test {

    @Test void refundReceiptFailureDoesNotUndoPersistedRefund(){var payments=mock(PaymentRepository.class);var refunds=mock(RefundRepository.class);var enrollments=mock(EnrollmentRepository.class);var gateway=mock(PaymentGateway.class);var email=mock(EmailService.class);var s=new RefundService(payments,refunds,enrollments,gateway,email);User u=new User();u.setId(247);u.setRole("student");u.setEmail("student@example.test");u.setName("Student");Course c=new Course();c.setId(248);c.setTitle("Networks");var amount=new java.math.BigDecimal("100.00");Payment p=new Payment("ord247",u,c,amount,"INR");p.setId(249);p.setPaymentId("pay247");p.setStatus("success");p.setCreatedAt(LocalDateTime.now());when(payments.findByPaymentIdForUpdate("pay247")).thenReturn(Optional.of(p));when(gateway.executeRefund("pay247",amount,"Requested refund")).thenReturn("rfd247");when(enrollments.existsByStudentIdAndCourseId(247,248)).thenReturn(true);doThrow(new IllegalStateException("SMTP unavailable")).when(email).sendRefundConfirmationEmail(eq(u.getEmail()),eq(u.getName()),eq(c.getTitle()),eq("ord247"),eq("rfd247"),any(java.math.BigDecimal.class),eq("Requested refund"));var response=s.processRefund(u,new RefundRequest("pay247",amount,"Requested refund"));assertEquals("rfd247",response.getRefundId());assertTrue(response.isEnrollmentRevoked());assertEquals("refunded",p.getRefundStatus());verify(refunds).save(any(Refund.class));verify(payments).save(p);verify(email).sendRefundConfirmationEmail(eq(u.getEmail()),eq(u.getName()),eq(c.getTitle()),eq("ord247"),eq("rfd247"),any(java.math.BigDecimal.class),eq("Requested refund"));}

}
