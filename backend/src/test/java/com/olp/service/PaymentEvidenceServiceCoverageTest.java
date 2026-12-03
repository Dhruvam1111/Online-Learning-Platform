package com.olp.service;
import com.olp.entity.*;
import com.olp.repository.PaymentRepository;
import org.junit.jupiter.api.*;
import org.springframework.security.access.AccessDeniedException;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class PaymentEvidenceServiceCoverageTest {
    PaymentAuditService audit=mock(PaymentAuditService.class);
    PaymentRepository payments=mock(PaymentRepository.class);
    PaymentEvidenceService service=new PaymentEvidenceService(audit,payments);
    User student=new User(), admin=new User(), other=new User();
    Course course=new Course(); Payment payment;
    @BeforeEach void setup(){
        student.setId(1);student.setRole("student");admin.setId(2);admin.setRole("admin");other.setId(3);other.setRole("student");
        course.setId(10);payment=new Payment("order",student,course,BigDecimal.TEN,"INR");
        when(payments.findByOrderIdForUpdate("order")).thenReturn(Optional.of(payment));
        when(payments.findByOrderId("order")).thenReturn(Optional.of(payment));
    }
    @Test void acceptChecksOwnershipAndPolicy(){
        assertThrows(AccessDeniedException.class,()->service.accept(null,"order",CheckoutPolicy.VERSION));
        assertThrows(IllegalArgumentException.class,()->service.accept(student,"missing",CheckoutPolicy.VERSION));
        assertThrows(AccessDeniedException.class,()->service.accept(other,"order",CheckoutPolicy.VERSION));
        assertThrows(IllegalArgumentException.class,()->service.accept(student,"order","old"));
        verifyNoInteractions(audit);
        service.accept(student,"order",CheckoutPolicy.VERSION);
        verify(audit).record("accepted-policy-order","order.policy.accepted",Map.of("orderId","order","studentId",1,"courseId",10,"policyVersion",CheckoutPolicy.VERSION,"policyText",CheckoutPolicy.TEXT));
    }
    @Test void evidenceRequiresAdminAndExistingOrder(){
        assertThrows(AccessDeniedException.class,()->service.evidence(null,"order"));
        assertThrows(AccessDeniedException.class,()->service.evidence(student,"order"));
        assertThrows(IllegalArgumentException.class,()->service.evidence(admin,"missing"));
        verifyNoInteractions(audit);
    }
    @Test void evidenceFiltersAccessAndHandlesAbsentSnapshots(){
        Map<String,Object> match=Map.of("studentId",1,"courseId",10);
        Map<String,Object> otherStudent=Map.of("studentId",3,"courseId",10);
        Map<String,Object> otherCourse=Map.of("studentId",1,"courseId",11);
        when(audit.list("course.access")).thenReturn(List.of(match,otherStudent,otherCourse));
        var result=service.evidence(admin,"order");
        assertEquals("created",result.get("paymentStatus"));
        assertEquals(Map.of(),result.get("enrollmentSnapshot")); assertEquals(Map.of(),result.get("policyAcceptance"));
        assertEquals(List.of(match),result.get("accessHistory"));
        when(audit.exists("enrollment-order")).thenReturn(true);when(audit.exists("accepted-policy-order")).thenReturn(true);
        when(audit.get("enrollment-order")).thenReturn(Map.of("enrolled",true));
        when(audit.get("accepted-policy-order")).thenReturn(Map.of("policyVersion",CheckoutPolicy.VERSION));
        var updated=service.evidence(admin,"order");
        assertEquals(Map.of("enrolled",true),updated.get("enrollmentSnapshot"));
        assertEquals(Map.of("policyVersion",CheckoutPolicy.VERSION),updated.get("policyAcceptance"));
    }
}
