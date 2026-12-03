package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.io.IOException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class InstructorPayoutHistoryServiceBatch94Test {

    final InstructorEarningRepository earnings=mock(InstructorEarningRepository.class);
    final InstructorPayoutRepository payouts=mock(InstructorPayoutRepository.class);
    final PaymentAuditService audit=mock(PaymentAuditService.class);
    final UserRepository users=mock(UserRepository.class);
    final InstructorPayoutHistoryService service=new InstructorPayoutHistoryService(payouts,earnings,mock(WebhookEventRepository.class),audit,users);
    InstructorEarning earning(int id,String status) {
        InstructorEarning e=new InstructorEarning(); e.setId(id); e.setPayoutStatus(status);
        e.setNetInstructorEarning(new BigDecimal("45.125")); e.setCreatedAt(LocalDateTime.of(2026,1,1,0,0)); return e;
    }
    @SuppressWarnings("unchecked")
    List<PayoutHistoryItemDto> reconcile(Integer id) {return ReflectionTestUtils.invokeMethod(service,"buildReconciledPayoutItems",(Object)id);}
    @Test void ledgerIncludesPaidAndDisputedButNotUnpaid() {
        InstructorEarning paid=earning(1,"paid"), disputed=earning(2,"disputed_paid"), unpaid=earning(3,"unpaid");
        User owner=new User(); owner.setId(9); owner.setName("Teacher"); paid.setInstructor(owner);
        Course course=new Course(); course.setTitle("Networks"); paid.setCourse(course);
        Payment payment=new Payment(); payment.setCurrency("USD"); payment.setOrderId("order-1"); paid.setPayment(payment);
        when(earnings.findAll()).thenReturn(List.of(paid,disputed,unpaid));
        List<PayoutHistoryItemDto> result=reconcile(null);
        assertEquals(2,result.size()); PayoutHistoryItemDto a=result.get(0), b=result.get(1);
        assertEquals("successful",a.getStatus()); assertEquals("USD",a.getCurrency()); assertEquals("Teacher",a.getInstructorName());
        assertEquals(List.of("Networks"),a.getCourseTitles()); assertEquals(paid.getCreatedAt(),a.getSettledAt());
        assertEquals(new BigDecimal("45.13"),a.getAmount()); assertEquals("held",b.getStatus());
        assertEquals("successful",b.getUnderlyingStatus()); assertTrue(b.getHoldReason().contains("dispute"));
    }
    @Test void legacyAuditDeduplicatesAndPreservesGrossAndNet() {
        Map<String,Object> row=new HashMap<>(); row.put("instructorId",9); row.put("eventId","legacy-1"); row.put("amount","80");
        row.put("grossRoyalty","100"); row.put("status","settled"); row.put("earningIds",List.of(4));
        when(audit.list("payout.settled")).thenReturn(List.of(row,row));
        when(earnings.findByInstructorIdOrderByCreatedAtDesc(9)).thenReturn(List.of(earning(4,"paid")));
        List<PayoutHistoryItemDto> result=reconcile(9); assertEquals(1,result.size());
        PayoutHistoryItemDto a=result.get(0); assertEquals("LEGACY_AUDIT",a.getSource()); assertEquals("legacy-1",a.getGatewayReference());
        assertEquals(new BigDecimal("100.00"),a.getGrossRoyalty()); assertEquals(new BigDecimal("80.00"),a.getAmount()); assertEquals("Instructor #9",a.getInstructorName());
    }
    @Test void disputedLegacyEarningUsesExplicitHoldReason() {
        InstructorEarning held=earning(5,"halted");
        PayoutHistoryItemDto dto=ReflectionTestUtils.invokeMethod(service,"toDtoFromLegacyAudit",Map.of("status","paid"),"ref",null,List.of(99,5),Map.of(5,held),Map.of(5,"Manual review"));
        assertEquals("held",dto.getStatus()); assertEquals("successful",dto.getUnderlyingStatus()); assertEquals("Manual review",dto.getHoldReason());
    }
    @Test void disputedPaymentOverridesNormalEarningStatus() {
        InstructorEarning e=earning(8,"processing"); Payment payment=new Payment(); payment.setStatus("disputed"); payment.setOrderId("order-8"); e.setPayment(payment);
        PayoutHistoryItemDto dto=ReflectionTestUtils.invokeMethod(service,"toDtoFromEarning",e,"reference",Map.of());
        assertEquals("held",dto.getStatus()); assertEquals("pending",dto.getUnderlyingStatus()); assertEquals("Active payment dispute on order order-8",dto.getHoldReason());
    }
    @Test void heldEarningWithoutPaymentUsesPolicyReviewReason() {
        PayoutHistoryItemDto dto=ReflectionTestUtils.invokeMethod(service,"toDtoFromEarning",earning(7,"halted"),"reference",Map.of());
        assertEquals("held",dto.getStatus()); assertEquals("pending",dto.getUnderlyingStatus()); assertEquals("Payout held pending dispute or policy review",dto.getHoldReason());
    }

}
