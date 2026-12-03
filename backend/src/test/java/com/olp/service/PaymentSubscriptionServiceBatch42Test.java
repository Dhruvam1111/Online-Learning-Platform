package com.olp.service;

import com.olp.entity.*;
import com.olp.repository.*;
import org.junit.jupiter.api.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class PaymentSubscriptionServiceBatch42Test {
    private final PaymentAuditService audit = mock(PaymentAuditService.class);
    private final WalletRepository locks = mock(WalletRepository.class);
    private final SimulatedPaymentMethods methods = mock(SimulatedPaymentMethods.class);
    private final PaymentService payments = mock(PaymentService.class);
    private final CourseRepository courses = mock(CourseRepository.class);
    private final PaymentPolicyService policies = mock(PaymentPolicyService.class);
    private final PaymentSubscriptionService service = new PaymentSubscriptionService(audit,locks,methods,payments,courses,policies);
    private final User user = new User();
    private final Course course = new Course();
    @BeforeEach void setup() { user.setId(7); user.setRole("student"); user.setEmail("student@example.com"); course.setId(10); course.setTitle("Java"); course.setStatus(CourseStatus.PUBLISHED); }
    private Map<String,Object> state(Instant due, String status, int owner) {
        Map<String,Object> s = Map.of("id","sub_test","owner",owner,"courseId",10,"status",status,"nextRenewalAt",due.toString(),"token","abc");
        when(audit.get("sub_test")).thenReturn(s); return s;
    }
    @Test void defaultPlanWithoutEmailAndDisplayName() {
        when(methods.list(user)).thenReturn(List.of(Map.of("token","abc","method","card")));
        when(courses.findById(10)).thenReturn(Optional.of(course)); when(policies.price(course)).thenReturn(BigDecimal.TEN);
        var result = service.create(user,10,"abc",true,null,"  ",null,null);
        assertEquals("Monthly Plan",result.get("planName")); assertEquals(1,result.get("durationMonths")); assertEquals(BigDecimal.TEN,result.get("totalPlanCost")); assertEquals("CARD (ends in abc)",result.get("paymentMethodSummary"));
    }
    @Test void missingSavedMethodAndNullUserRejected() {
        assertThrows(AccessDeniedException.class, () -> service.list(null));
        when(methods.list(user)).thenReturn(List.of(Map.of("token","abc")));
        assertThrows(IllegalArgumentException.class, () -> service.create(user,10,null,true));
        assertThrows(IllegalArgumentException.class, () -> service.create(user,10,"other",true));
    }
    @Test void otherOwnerCannotCancel() {
        state(Instant.now(),"active",9);
        assertThrows(AccessDeniedException.class, () -> service.cancel(user,"sub_test")); verify(audit,never()).record(anyString(),anyString(),anyMap());
    }
    @Test void invalidApprovalIdAndMissingConsentRejected() {
        state(Instant.now().minusSeconds(60),"active",7);
        for(String id : Arrays.asList(null,"bad id")) assertThrows(IllegalArgumentException.class, () -> service.approve(user,"sub_test",true,BigDecimal.TEN,id));
        assertThrows(IllegalArgumentException.class, () -> service.approve(user,"sub_test",false,BigDecimal.TEN,"req"));
        verifyNoInteractions(payments);
    }
    @Test void repeatedApprovalReturnsStoredResult() {
        state(Instant.now(),"active",7); Map<String,Object> result = Map.of("orderId","old");
        when(audit.exists("approve-sub_test-req")).thenReturn(true); when(audit.get("approve-sub_test-req")).thenReturn(result);
        assertEquals(result,service.approve(user,"sub_test",true,BigDecimal.TEN,"req")); verifyNoInteractions(payments);
    }
    @Test void cancelledAndPrematureRenewalsRejected() {
        state(Instant.now().plusSeconds(86400),"cancelled",7);
        assertThrows(IllegalStateException.class, () -> service.approve(user,"sub_test",true,BigDecimal.TEN,"req"));
        state(Instant.now().plusSeconds(86400),"active",7);
        assertThrows(IllegalStateException.class, () -> service.approve(user,"sub_test",true,BigDecimal.TEN,"req")); verifyNoInteractions(payments);
    }
    @Test void noticesOnlyForDueActiveSubscriptions() {
        var stored = state(Instant.now().plusSeconds(600),"active",7);
        when(audit.list("subscription.created")).thenReturn(List.of(stored)); service.prepareNotices();
        verify(audit).record(startsWith("notice-sub_test-"),eq("subscription.notice"),argThat(m -> Integer.valueOf(7).equals(m.get("owner"))));
    }
    @Test void quoteRejectsMissingAndDraftCourses() {
        state(Instant.now(),"active",7);
        assertThrows(IllegalArgumentException.class, () -> service.quote(user,"sub_test"));
        course.setStatus(CourseStatus.DRAFT); when(courses.findById(10)).thenReturn(Optional.of(course));
        assertThrows(IllegalStateException.class, () -> service.quote(user,"sub_test"));
    }

}
