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
class PaymentServiceBatch214Test {

    @Test void settlementUsesStoredCommissionAndCaptureMetadata(){PaymentRepository payments=mock(PaymentRepository.class);EnrollmentRepository enrollments=mock(EnrollmentRepository.class);InstructorEarningRepository earnings=mock(InstructorEarningRepository.class);PaymentAuditService audit=mock(PaymentAuditService.class);PaymentSettlementService settlement=mock(PaymentSettlementService.class);PaymentPolicyService policies=mock(PaymentPolicyService.class);EmailService email=mock(EmailService.class);var s=new PaymentService(payments,mock(CourseRepository.class),enrollments,earnings,mock(CouponService.class),email,mock(InvoiceService.class),mock(UserRepository.class));org.springframework.test.util.ReflectionTestUtils.setField(s,"audit",audit);org.springframework.test.util.ReflectionTestUtils.setField(s,"settlement",settlement);org.springframework.test.util.ReflectionTestUtils.setField(s,"policies",policies);User student=new User();student.setId(214);student.setName("Student");student.setEmail("student@example.test");User instructor=new User();instructor.setId(215);Course c=new Course();c.setId(216);c.setTitle("Networks");c.setInstructor(instructor);Payment p=new Payment();p.setId(217);p.setOrderId("order-214");p.setPaymentId("payment-214");p.setCourse(c);p.setStudent(student);p.setAmount(new java.math.BigDecimal("100"));p.setCurrency("INR");Map<String,Object> policy=Map.of("commissionRate",new java.math.BigDecimal("0.15"));when(policies.forOrder("order-214")).thenReturn(policy);when(policies.value(policy,"commissionRate")).thenReturn(new java.math.BigDecimal("0.15"));when(settlement.forOrder(p)).thenReturn(Map.of("providerCurrency","INR"));org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"processSuccessfulSettlement",p,student);assertEquals("success",p.getStatus());assertEquals(new java.math.BigDecimal("15.00"),p.getPlatformFee());assertEquals(new java.math.BigDecimal("85.00"),p.getInstructorEarning());verify(audit).record(eq("gateway-capture-order-214"),eq("gateway.capture"),argThat(m->"INR".equals(m.get("providerCurrency"))));verify(earnings).save(any(InstructorEarning.class));verify(enrollments).save(any(Enrollment.class));}

}
