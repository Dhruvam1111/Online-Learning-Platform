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
class PaymentServiceBatch194Test {

    final PaymentRepository payments=mock(PaymentRepository.class); final CourseRepository courses=mock(CourseRepository.class);
    final PaymentPolicyService policies=mock(PaymentPolicyService.class); final PaymentGateway gateway=mock(PaymentGateway.class); final PaymentSettlementService settlement=mock(PaymentSettlementService.class); final FraudDetectionService fraud=mock(FraudDetectionService.class); final PaymentAuditService audit=mock(PaymentAuditService.class);
    final PaymentService service=new PaymentService(payments,courses,mock(EnrollmentRepository.class),mock(InstructorEarningRepository.class),mock(CouponService.class),mock(EmailService.class),mock(InvoiceService.class),mock(UserRepository.class));
    final User student=new User(); final Course course=new Course();
    final java.math.BigDecimal price=new java.math.BigDecimal("100.00"), provider=new java.math.BigDecimal("1.25"), tax=new java.math.BigDecimal("0.18");
    final Map<String,Object> quote=Map.of("providerCurrency","USD","providerAmount",provider,"fxRoundingInr",java.math.BigDecimal.ZERO);
    CreatePaymentOrderRequest setup(){student.setId(194);student.setRole("student");student.setName("Student");student.setEmail("student@example.test");course.setId(195);course.setTitle("Networks");course.setStatus(CourseStatus.PUBLISHED);when(courses.findById(195)).thenReturn(Optional.of(course));when(policies.price(course)).thenReturn(price);when(policies.value(anyMap(),eq("taxRate"))).thenReturn(tax);when(policies.forOrder("order-194")).thenReturn(Map.of("taxRate",tax));when(settlement.quote(price,"USD")).thenReturn(quote);when(gateway.createGatewayOrder(provider,"USD","course-195","Networks")).thenReturn("order-194");when(fraud.evaluateRisk(eq(student),argThat(a->a.compareTo(price)==0))).thenReturn(new FraudDetectionService.RiskAssessment(35,"MEDIUM",List.of("velocity")));when(payments.save(any(Payment.class))).thenAnswer(i->{Payment p=i.getArgument(0);p.setId(196);return p;});org.springframework.test.util.ReflectionTestUtils.setField(service,"policies",policies);org.springframework.test.util.ReflectionTestUtils.setField(service,"gateway",gateway);org.springframework.test.util.ReflectionTestUtils.setField(service,"settlement",settlement);org.springframework.test.util.ReflectionTestUtils.setField(service,"fraud",fraud);org.springframework.test.util.ReflectionTestUtils.setField(service,"audit",audit);CreatePaymentOrderRequest req=new CreatePaymentOrderRequest();req.setCourseId(195);req.setSettlementCurrency("USD");req.setPolicyAcceptedVersion(CheckoutPolicy.VERSION);return req;}
    @Test void providerQuotePolicyAndRiskArePersistedTogether(){var result=service.createPaymentOrder(student,setup());assertEquals("order-194",result.getOrderId());assertEquals(price,result.getAmount());assertEquals("USD",result.getSettlementCurrency());assertEquals(provider,result.getSettlementAmount());assertEquals(Integer.valueOf(35),result.getRiskScore());verify(settlement).record("order-194",quote);verify(policies).snapshot("order-194",course);verify(audit).record(eq("accepted-policy-order-194"),eq("order.policy.accepted"),anyMap());verify(audit).record(eq("risk-order-194"),eq("order.risk"),anyMap());ArgumentCaptor<Payment> captured=ArgumentCaptor.forClass(Payment.class);verify(payments,times(2)).save(captured.capture());assertEquals(Integer.valueOf(35),captured.getValue().getRiskScore());}
    @Test void outdatedPolicyCannotSaveOrder(){var req=setup();req.setPolicyAcceptedVersion("outdated");assertEquals("Review the current refund policy.",assertThrows(IllegalArgumentException.class,()->service.createPaymentOrder(student,req)).getMessage());verify(payments,never()).save(any());verifyNoInteractions(fraud);}
    @Test void blankGatewayReferenceCannotSaveOrder(){var req=setup();when(gateway.createGatewayOrder(provider,"USD","course-195","Networks")).thenReturn(" ");assertThrows(IllegalStateException.class,()->service.createPaymentOrder(student,req));verify(payments,never()).save(any());verify(settlement,never()).record(anyString(),anyMap());}

}
