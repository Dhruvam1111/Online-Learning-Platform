package com.olp.service;

import com.olp.entity.*;
import com.olp.repository.*;
import com.olp.exception.ResourceNotFoundException;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InstructorPayoutHistoryServiceTest {
    private final InstructorPayoutRepository payouts = mock(InstructorPayoutRepository.class);
    private final InstructorEarningRepository earnings = mock(InstructorEarningRepository.class);
    private final WebhookEventRepository webhooks = mock(WebhookEventRepository.class);
    private final PaymentAuditService audit = mock(PaymentAuditService.class);
    private final UserRepository users = mock(UserRepository.class);
    private final InstructorPayoutHistoryService service = new InstructorPayoutHistoryService(payouts, earnings, webhooks, audit, users);
    private final User instructor = new User("Teacher", "teacher@example.com", "hash", "instructor", "active");
    private final LocalDateTime date = LocalDateTime.of(2026, 1, 10, 12, 0);

    @BeforeEach void setup() {
        instructor.setId(7);
        when(payouts.save(any(InstructorPayout.class))).thenAnswer(i -> i.getArgument(0));
    }
    private InstructorPayout payout(String reference, String status) {
        InstructorPayout p = new InstructorPayout();
        p.setInstructor(instructor); p.setGatewayReference(reference); p.setStatus(status);
        p.setAmount(new BigDecimal("100.00")); p.setPayoutDate(date); p.setEarningIdList(List.of());
        return p;
    }
    private InstructorEarning earning(String status) {
        InstructorEarning e = new InstructorEarning(); e.setId(11); e.setInstructor(instructor);
        e.setNetInstructorEarning(new BigDecimal("80.00")); e.setCreatedAt(date); e.setPayoutStatus(status);
        return e;
    }
    @ParameterizedTest @CsvSource({"paid,successful", "settled,successful", "processing,pending", "unpaid,pending", "rejected,failed", "delayed,delayed", "disputed,held", "unknown,pending"})
    void normalizesStatus(String input, String expected) {
        assertEquals(expected, InstructorPayoutHistoryService.normalizeStatus(input));
    }
    @ParameterizedTest @CsvSource({"payout.pending,pending", "payout.processing,pending", "payout.successful,successful", "payout.failed,failed", "payout.delayed,delayed"})
    void mapsWebhook(String input, String expected) {
        assertEquals(expected, InstructorPayoutHistoryService.mapWebhookEventToStatus(input));
    }
    @Test void statusDefaultsAndInvalidWebhook() {
        assertEquals("pending", InstructorPayoutHistoryService.normalizeStatus(null));
        assertEquals("pending", InstructorPayoutHistoryService.normalizeStatus(" "));
        assertThrows(IllegalArgumentException.class, () -> InstructorPayoutHistoryService.mapWebhookEventToStatus(null));
        assertThrows(IllegalArgumentException.class, () -> InstructorPayoutHistoryService.mapWebhookEventToStatus("unknown"));
    }
    @Test void resolvesAuthenticatedPrincipalAndEmail() {
        Authentication auth = mock(Authentication.class);
        assertThrows(AccessDeniedException.class, () -> service.resolveUser(null));
        assertThrows(AccessDeniedException.class, () -> service.resolveUser(auth));
        when(auth.isAuthenticated()).thenReturn(true);
        when(auth.getPrincipal()).thenReturn(instructor);
        assertSame(instructor, service.resolveUser(auth));
        when(auth.getPrincipal()).thenReturn("teacher@example.com");
        when(auth.getName()).thenReturn("teacher@example.com");
        assertThrows(AccessDeniedException.class, () -> service.resolveUser(auth));
        when(users.findByEmail("teacher@example.com")).thenReturn(Optional.of(instructor));
        assertSame(instructor, service.resolveUser(auth));
    }
    @Test void recordsSettlementAndReusesExistingRecord() {
        var p = service.recordSettledPayout(instructor, "ref", new BigDecimal("80.126"), new BigDecimal("100"), new BigDecimal("10"), new BigDecimal("9.874"), "Bank", "IFSC", "1234", List.of(11));
        assertEquals(new BigDecimal("80.13"), p.getAmount());
        assertEquals("successful", p.getStatus()); assertEquals(List.of(11), p.getEarningIdList());
        assertNotNull(p.getSettledAt());
        when(payouts.findByGatewayReference("ref")).thenReturn(Optional.of(p));
        assertSame(p, service.recordSettledPayout(instructor,"ref",null,null,null,null,null,null,null,null));
        assertNull(service.recordSettledPayout(null,"ref",null,null,null,null,null,null,null,null));
        assertNull(service.recordSettledPayout(instructor,null,null,null,null,null,null,null,null,null));
        assertNull(service.recordSettledPayout(instructor," ",null,null,null,null,null,null,null,null));
        verify(payouts, times(1)).save(any(InstructorPayout.class));
    }
    @Test void webhookUpdatesPayoutAndLinkedEarning() {
        var p = payout("ref", "pending"); p.setEarningIdList(List.of(11));
        var e = earning("unpaid");
        when(payouts.findByGatewayReferenceForUpdate("ref")).thenReturn(Optional.of(p));
        when(earnings.findAllById(List.of(11))).thenReturn(List.of(e));
        service.applyPayoutWebhookByReference("ref","payout.failed","evt1"," failed ");
        assertEquals("failed",p.getStatus()); assertEquals("failed",p.getStatusReason()); assertEquals("failed",e.getPayoutStatus());
        service.applyPayoutWebhookByReference("ref","payout.successful","evt2",null);
        assertEquals("successful",p.getStatus()); assertEquals("paid",e.getPayoutStatus()); assertNull(p.getStatusReason()); assertNotNull(p.getSettledAt());
        service.applyPayoutWebhookByReference("ref","payout.pending","evt3",null);
        assertEquals("successful",p.getStatus()); assertEquals("evt2",p.getLastWebhookEventId());
        verify(payouts,times(2)).save(p); verify(earnings,times(2)).save(e);
    }
    @Test void rejectsUnknownAndHeldPayouts() {
        assertThrows(IllegalArgumentException.class, () -> service.applyPayoutWebhookByReference("missing","payout.failed","e",null));
        var p = payout("ref","held"); p.setDisputeActive(true);
        when(payouts.findByGatewayReferenceForUpdate("ref")).thenReturn(Optional.of(p));
        assertThrows(IllegalStateException.class, () -> service.applyPayoutWebhookByReference("ref","payout.successful","e",null));
        verify(payouts,never()).save(any(InstructorPayout.class));
    }
    @Test void syncCreatesPayoutForEarning() {
        var e = earning("unpaid"); when(earnings.findById(11)).thenReturn(Optional.of(e));
        service.syncPayoutWebhookForEarning(null,99,null,"payout.failed","e",null);
        service.syncPayoutWebhookForEarning(null,11," ref ","payout.delayed","e"," bank delay ");
        var captor = org.mockito.ArgumentCaptor.forClass(InstructorPayout.class);
        verify(payouts).save(captor.capture()); var p=captor.getValue();
        assertEquals("ref",p.getGatewayReference()); assertEquals("delayed",p.getStatus());
        assertEquals("bank delay",p.getStatusReason()); assertEquals(new BigDecimal("80.00"),p.getAmount());
    }
    @Test void adminHoldAndReleaseRestoreStatus() {
        var e=earning("unpaid"); var p=payout("ref","pending"); p.setEarningIdList(List.of(11));
        when(payouts.findByInstructorIdOrderByPayoutDateDesc(7)).thenReturn(List.of(p));
        when(earnings.findAllById(List.of(11))).thenReturn(List.of(e));
        service.applyAdminHoldState(e,true," review ");
        assertEquals("held",p.getStatus()); assertEquals("pending",p.getPreHoldStatus()); assertEquals("review",p.getDisputeReason());
        service.applyAdminHoldState(e,false," cleared ");
        assertEquals("pending",p.getStatus()); assertFalse(p.getDisputeActive()); assertEquals("Hold released: cleared",p.getStatusReason());
    }
    @Test void disputeOpenedAndWonRestoresPriorStatus() {
        var e=earning("paid"); var p=payout("ref","successful"); p.setEarningIdList(List.of(11));
        Payment payment=new Payment(); payment.setId(9);
        when(earnings.findByPaymentId(9)).thenReturn(List.of(e));
        when(payouts.findByInstructorIdOrderByPayoutDateDesc(7)).thenReturn(List.of(p));
        when(earnings.findAllById(List.of(11))).thenReturn(List.of(e));
        service.applyDisputeState(payment,true,null,"evt1","chargeback");
        assertEquals("held",p.getStatus()); assertTrue(p.getDisputeActive());
        service.applyDisputeState(payment,false,"won","evt2",null);
        assertEquals("successful",p.getStatus()); assertFalse(p.getDisputeActive()); assertNull(p.getHeldAt());
    }
    @Test void historyAggregatesStatusesAndAppliesFilters() {
        var held=payout("hold-1","pending"); held.setDisputeActive(true);
        when(payouts.findByInstructorIdOrderByPayoutDateDesc(7)).thenReturn(List.of(payout("ok-1","successful"), payout("fail-1","failed"), payout("delay-1","delayed"), payout("pending-1","pending"), held));
        var summary=service.getPayoutStatusSummary(instructor,null);
        assertEquals(5,summary.getTotalPayoutsCount()); assertEquals(1,summary.getHeldCount());
        assertEquals(1,summary.getSuccessfulCount()); assertEquals(1,summary.getFailedCount()); assertEquals(1,summary.getDelayedCount()); assertEquals(1,summary.getPendingCount());
        assertEquals(new BigDecimal("100.00"),summary.getSuccessfulAmount());
        var result=service.getPayoutHistory(instructor,null,"successful","2026-01-01","2026-01-31","OK",0,10);
        assertEquals(1,result.getTotalElements()); assertEquals("ok-1",result.getPayouts().get(0).getGatewayReference());
        assertEquals(0,service.getPayoutHistory(instructor,null,null,"2026-02-01",null,null,0,10).getTotalElements());
        assertEquals(0,service.getPayoutHistory(instructor,null,null,null,null,null,9,1).getPayouts().size());
        var detail=service.getPayoutDetail(instructor," OK-1 "); assertEquals("ok-1",detail.getPayout().getGatewayReference()); assertTrue(detail.getTimeline().isEmpty());
        assertThrows(ResourceNotFoundException.class, () -> service.getPayoutDetail(instructor,"missing"));
    }
    @Test void historyValidatesAccessAndFilters() {
        assertThrows(AccessDeniedException.class, () -> service.getPayoutStatusSummary(null,null));
        assertThrows(AccessDeniedException.class, () -> service.getPayoutStatusSummary(instructor,99));
        assertThrows(IllegalArgumentException.class, () -> service.getPayoutHistory(instructor,null,null,null,null,null,-1,10));
        assertThrows(IllegalArgumentException.class, () -> service.getPayoutHistory(instructor,null,null,null,null,null,0,201));
        assertThrows(IllegalArgumentException.class, () -> service.getPayoutHistory(instructor,null,"bad",null,null,null,0,10));
        assertThrows(IllegalArgumentException.class, () -> service.getPayoutHistory(instructor,null,null,"bad",null,null,0,10));
        assertThrows(IllegalArgumentException.class, () -> service.getPayoutHistory(instructor,null,null,"2026-02-01","2026-01-01",null,0,10));
        assertThrows(IllegalArgumentException.class, () -> service.getPayoutDetail(instructor," "));
    }
}
