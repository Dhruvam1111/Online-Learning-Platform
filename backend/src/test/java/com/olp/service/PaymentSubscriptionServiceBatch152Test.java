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
class PaymentSubscriptionServiceBatch152Test {

    final PaymentAuditService audit=mock(PaymentAuditService.class);final WalletRepository locks=mock(WalletRepository.class);final SimulatedPaymentMethods methods=mock(SimulatedPaymentMethods.class);final CourseRepository courses=mock(CourseRepository.class);final PaymentPolicyService policies=mock(PaymentPolicyService.class);final EmailService email=mock(EmailService.class);
    final PaymentSubscriptionService service=new PaymentSubscriptionService(audit,locks,methods,mock(PaymentService.class),courses,policies,email);
    User student(){User u=new User();u.setId(7);u.setRole("student");u.setName("Learner");u.setEmail("learner@example.com");return u;}
    void setup(User u){Course c=new Course();c.setId(9);c.setTitle("Networks");c.setStatus(CourseStatus.PUBLISHED);when(courses.findById(9)).thenReturn(Optional.of(c));when(policies.price(c)).thenReturn(new java.math.BigDecimal("100.00"));when(methods.list(u)).thenReturn(List.of(Map.of("token","token1234","method","card")));when(audit.list("subscription.created")).thenReturn(List.of());}
    @Test void notificationFailureDoesNotUndoSubscription(){User u=student();setup(u);doThrow(new IllegalStateException("mock mail failure")).when(email).sendSubscriptionConfirmationEmail(anyString(),anyString(),anyString(),anyString(),anyInt(),any(),any(),anyString(),anyString(),anyString());Map<String,Object> state=service.create(u,9,"token1234",true,3,"",null,null);assertEquals("active",state.get("status"));assertEquals("3-Month Plan",state.get("planName"));assertEquals(new java.math.BigDecimal("300.00"),state.get("totalPlanCost"));verify(audit).record(eq(state.get("id").toString()),eq("subscription.created"),anyMap());verify(email).sendSubscriptionConfirmationEmail(anyString(),anyString(),anyString(),anyString(),anyInt(),any(),any(),anyString(),anyString(),anyString());}
    @Test void zeroDurationAndZeroTotalUseMonthlyDefaults(){User u=student();setup(u);Map<String,Object> state=service.create(u,9,"token1234",true,0,null,null,java.math.BigDecimal.ZERO);assertEquals(1,state.get("durationMonths"));assertEquals("Monthly Plan",state.get("planName"));assertEquals(new java.math.BigDecimal("100.00"),state.get("totalPlanCost"));}

}
