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
class PaymentSubscriptionServiceBatch136Test {

    final PaymentAuditService audit=mock(PaymentAuditService.class);
    final WalletRepository locks=mock(WalletRepository.class);
    final SimulatedPaymentMethods methods=mock(SimulatedPaymentMethods.class);
    final CourseRepository courses=mock(CourseRepository.class);
    final PaymentPolicyService policies=mock(PaymentPolicyService.class);
    final PaymentSubscriptionService service=new PaymentSubscriptionService(audit,locks,methods,mock(PaymentService.class),courses,policies);
    @Test void fourArgumentCreateUsesMonthlyPlanDefaults(){User student=new User();student.setId(1);student.setRole("student");student.setEmail("student@example.test");Course c=new Course();c.setId(2);c.setStatus(CourseStatus.PUBLISHED);c.setTitle("Networks");when(methods.list(student)).thenReturn(List.of(Map.of("token","abc123","displayName","Saved card")));when(courses.findById(2)).thenReturn(Optional.of(c));when(policies.price(c)).thenReturn(new java.math.BigDecimal("199.00"));when(audit.list("subscription.created")).thenReturn(List.of());var result=service.create(student,2,"abc123",true);assertEquals("Monthly Plan",result.get("planName"));assertEquals(1,result.get("durationMonths"));assertEquals(new java.math.BigDecimal("199.00"),result.get("totalPlanCost"));assertEquals("Saved card",result.get("paymentMethodSummary"));verify(locks).lockStudent(1);verify(audit).record(eq((String)result.get("id")),eq("subscription.created"),anyMap());}

}
