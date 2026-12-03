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
class PaymentServiceBatch189Test {

    final PaymentRepository payments=mock(PaymentRepository.class);final EnrollmentRepository enrollments=mock(EnrollmentRepository.class);final InstructorEarningRepository earnings=mock(InstructorEarningRepository.class);final CouponService coupons=mock(CouponService.class);final EmailService emails=mock(EmailService.class);final InvoiceService invoices=mock(InvoiceService.class);final PaymentAuditService audit=mock(PaymentAuditService.class);
    final PaymentService service=new PaymentService(payments,mock(CourseRepository.class),enrollments,earnings,coupons,emails,invoices,mock(UserRepository.class));
    final User student=new User(); final Course course=new Course(); final Payment payment=new Payment();
    void setup(){student.setId(188);student.setName("Student");student.setEmail("student@example.test");course.setId(189);course.setTitle("Networks");payment.setId(190);payment.setCourse(course);payment.setOrderId("order-test");payment.setPaymentId("pay-test");payment.setCurrency("INR");payment.setAmount(new java.math.BigDecimal("100.00"));}
    void settle(){org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"processSuccessfulSettlement",payment,student);}
    @Test void fullEnrollmentLimitPreventsNewEnrollment(){setup();course.setEnrollmentLimit(2);when(enrollments.countByCourseId(189)).thenReturn(2L);assertEquals("Course enrollment limit has been reached.",assertThrows(IllegalStateException.class,this::settle).getMessage());verify(enrollments,never()).save(any());}
    @Test void paymentAuditCouponAndInvoiceFailureAreHandled(){setup();course.setEnrollmentLimit(2);when(enrollments.countByCourseId(189)).thenReturn(1L);payment.setCouponCode("TEST");payment.setDiscountAmount(java.math.BigDecimal.TEN);payment.setWalletAmountUsed(new java.math.BigDecimal("25.00"));org.springframework.test.util.ReflectionTestUtils.setField(service,"audit",audit);when(invoices.generateInvoiceHtml(student,"order-test")).thenThrow(new IllegalStateException("invoice unavailable"));settle();assertEquals("success",payment.getStatus());assertEquals(new java.math.BigDecimal("25.00"),payment.getPlatformFee());assertEquals(new java.math.BigDecimal("100.00"),payment.getInstructorEarning());verify(enrollments).save(any(Enrollment.class));verify(coupons).recordRedemption("TEST",java.math.BigDecimal.TEN,"order-test",student);verify(audit).record(eq("gateway-capture-order-test"),eq("gateway.capture"),anyMap());verify(audit).record(eq("enrollment-order-test"),eq("enrollment.granted"),anyMap());}
    @Test void alreadyEnrolledStudentAndExistingEarningDoNotDuplicateRecords(){setup();User instructor=new User();instructor.setId(191);course.setInstructor(instructor);when(earnings.existsByPaymentId(190)).thenReturn(true);when(enrollments.existsByStudentIdAndCourseId(188,189)).thenReturn(true);settle();verify(earnings,never()).save(any());verify(enrollments,never()).save(any());assertEquals("success",payment.getStatus());}

}
