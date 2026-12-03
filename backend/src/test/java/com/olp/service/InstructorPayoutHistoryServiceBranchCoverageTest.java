package com.olp.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;

import com.olp.dto.PayoutDetailResponse;
import com.olp.dto.PayoutHistoryResponse;
import com.olp.entity.Course;
import com.olp.entity.InstructorEarning;
import com.olp.entity.InstructorPayout;
import com.olp.entity.Payment;
import com.olp.entity.User;
import com.olp.entity.WebhookEvent;
import com.olp.repository.InstructorEarningRepository;
import com.olp.repository.InstructorPayoutRepository;
import com.olp.repository.UserRepository;
import com.olp.repository.WebhookEventRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class InstructorPayoutHistoryServiceBranchCoverageTest {

    @Mock private InstructorPayoutRepository payoutRepository;
    @Mock private InstructorEarningRepository earningRepository;
    @Mock private WebhookEventRepository webhookEventRepository;
    @Mock private PaymentAuditService paymentAuditService;
    @Mock private UserRepository userRepository;

    private InstructorPayoutHistoryService service;

    private User instructor;
    private User admin;

    @BeforeEach
    void setUp() {
        service = new InstructorPayoutHistoryService(
                payoutRepository, earningRepository, webhookEventRepository, paymentAuditService, userRepository
        );
        instructor = new User();
        instructor.setId(10);
        instructor.setName("Prof");
        instructor.setRole("INSTRUCTOR");

        admin = new User();
        admin.setId(1);
        admin.setName("Admin");
        admin.setRole("ADMIN");
    }

    @Test
    void syncPayoutWebhook_allBranches() {
        InstructorPayout payout = new InstructorPayout();
        payout.setId(1);
        payout.setGatewayReference("REF-1");
        payout.setDisputeActive(false);
        payout.setStatus("pending");
        payout.setEarningIdList(List.of(101, 102, 103, 104));

        InstructorEarning eHeld = new InstructorEarning();
        eHeld.setId(101);
        eHeld.setPayoutStatus("halted");
        when(payoutRepository.findByGatewayReferenceForUpdate("REF-1")).thenReturn(Optional.of(payout));
        when(earningRepository.findAllById(List.of(101, 102, 103, 104))).thenReturn(List.of(eHeld));
        assertThrows(IllegalStateException.class,
                () -> service.applyPayoutWebhookByReference("REF-1", "payout.settled", "evt1", null));

        // Monotonic guard: successful cannot downgrade to pending/delayed
        payout.setStatus("successful");
        eHeld.setPayoutStatus("pending");
        service.applyPayoutWebhookByReference("REF-1", "payout.pending", "evt2", null);
        verify(payoutRepository, never()).save(any());

        // Successful with blank reason and null settledAt, plus mixed earning statuses
        payout.setStatus("pending");
        payout.setSettledAt(null);
        InstructorEarning eRefunded = new InstructorEarning(); eRefunded.setId(102); eRefunded.setPayoutStatus("refunded");
        InstructorEarning eRefundedPaid = new InstructorEarning(); eRefundedPaid.setId(103); eRefundedPaid.setPayoutStatus("refunded_paid");
        InstructorEarning eNormal = new InstructorEarning(); eNormal.setId(104); eNormal.setPayoutStatus("pending");
        when(earningRepository.findAllById(List.of(101, 102, 103, 104)))
                .thenReturn(Arrays.asList(eHeld, eRefunded, eRefundedPaid, eNormal));
        service.applyPayoutWebhookByReference("REF-1", "payout.successful", "evt3", "   ");
        assertNotNull(payout.getSettledAt());
        assertNull(payout.getStatusReason());
        verify(earningRepository).save(eNormal);
        verify(earningRepository, never()).save(eRefunded);

        // Failed with non-blank reason and already settled
        service.applyPayoutWebhookByReference("REF-1", "payout.failed", "evt4", "Bank rejected");
        assertEquals("Bank rejected", payout.getStatusReason());

        // Successful when settledAt is already non-null
        service.applyPayoutWebhookByReference("REF-1", "payout.successful", "evt5", null);
    }

    @Test
    void syncPayoutWebhookForEarning_allBranches() {
        InstructorEarning earning = new InstructorEarning();
        earning.setId(201);
        earning.setInstructor(instructor);
        earning.setNetInstructorEarning(new BigDecimal("100.00"));
        when(earningRepository.findById(201)).thenReturn(Optional.of(earning));

        // New payout with blank gatewayReference, null payment, non-blank reason
        when(payoutRepository.findByInstructorIdOrderByPayoutDateDesc(10)).thenReturn(Collections.emptyList());
        service.syncPayoutWebhookForEarning(null, 201, "   ", "payout.failed", "e1", "Declined");
        verify(payoutRepository).save(any(InstructorPayout.class));

        // Existing payout containing earningId=201, successful -> monotonic return on delayed
        InstructorPayout existing = new InstructorPayout();
        existing.setId(2);
        existing.setGatewayReference("REF-2");
        existing.setStatus("successful");
        existing.setDisputeActive(true);
        existing.setEarningIdList(new ArrayList<>(List.of(201)));
        when(payoutRepository.findByGatewayReferenceForUpdate("REF-2")).thenReturn(Optional.of(existing));
        service.syncPayoutWebhookForEarning(new Payment(), 201, "REF-2", "payout.delayed", "e2", null);

        // Existing payout NOT containing 201, status pending, disputeActive=true, settled -> keeps status & clears reason
        existing.setStatus("pending");
        existing.setEarningIdList(new ArrayList<>(List.of(999)));
        service.syncPayoutWebhookForEarning(new Payment(), 201, "REF-2", "payout.successful", "e3", "   ");
        assertTrue(existing.getEarningIdList().contains(201));
    }

    @Test
    void applyAdminHoldAndDisputeOutcome_branches() {
        InstructorEarning earning = new InstructorEarning();
        earning.setId(301);
        earning.setInstructor(instructor);

        InstructorPayout payout = new InstructorPayout();
        payout.setId(3);
        payout.setStatus("held");
        payout.setDisputeActive(true);
        payout.setPreHoldStatus("held");
        payout.setEarningIdList(List.of(301));
        when(payoutRepository.findByInstructorIdOrderByPayoutDateDesc(10)).thenReturn(List.of(payout));

        // halted=true when already held with blank reason
        service.applyAdminHoldState(earning, true, "   ");
        assertEquals("Payout held pending administrative dispute review", payout.getDisputeReason());

        // halted=false when preHoldStatus is "held" -> defaults to "pending", with non-blank reason
        when(earningRepository.findAllById(List.of(301))).thenReturn(List.of(earning));
        service.applyAdminHoldState(earning, false, "Cleared");
        assertEquals("pending", payout.getStatus());

        // halted=false with null reason and non-held preHoldStatus
        payout.setPreHoldStatus("delayed");
        service.applyAdminHoldState(earning, false, null);
        assertEquals("delayed", payout.getStatus());

        // applyDisputeStateForPayment "won" when preHoldStatus is "held" -> "successful"
        Payment pay = new Payment();
        pay.setId(77);
        pay.setOrderId("ORD-77");
        payout.setDisputeActive(true);
        payout.setPreHoldStatus("held");
        when(earningRepository.findByPaymentId(77)).thenReturn(List.of(earning));
        service.applyDisputeState(pay, false, "won", "evt-w", null);
        assertEquals("successful", payout.getStatus());
    }

    @Test
    void getPayoutHistory_validationAndCombinedSources() {
        assertThrows(AccessDeniedException.class, () -> service.getPayoutHistory(null, null, null, null, null, null, 0, 10));
        User student = new User(); student.setRole("STUDENT");
        assertThrows(AccessDeniedException.class, () -> service.getPayoutHistory(student, null, null, null, null, null, 0, 10));

        assertThrows(IllegalArgumentException.class, () -> service.getPayoutHistory(admin, null, null, null, null, null, -1, 10));
        assertThrows(IllegalArgumentException.class, () -> service.getPayoutHistory(admin, null, null, null, null, null, 1000001, 10));
        assertThrows(IllegalArgumentException.class, () -> service.getPayoutHistory(admin, null, null, null, null, null, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> service.getPayoutHistory(admin, null, null, null, null, null, 0, 201));
        assertThrows(IllegalArgumentException.class, () -> service.getPayoutHistory(admin, null, "bad_status", null, null, null, 0, 10));
        assertThrows(AccessDeniedException.class, () -> service.getPayoutHistory(instructor, 999, "ALL", null, null, null, 0, 10));

        // Persisted payout with null instructor, null currency, null gatewayReference, storedDisputeActive=true & blank reason
        InstructorPayout p1 = new InstructorPayout();
        p1.setId(10);
        p1.setInstructor(null);
        p1.setCurrency(null);
        p1.setGatewayReference(null);
        p1.setDisputeActive(true);
        p1.setDisputeReason("   ");
        p1.setStatus("held");
        p1.setEarningIdList(List.of(401, 999)); // 999 not in earningsById
        p1.setPayoutDate(LocalDateTime.now());

        // Persisted payout with storedDisputeActive=false, but linked earning has disputed status & blank holdReason
        InstructorPayout p2 = new InstructorPayout();
        p2.setId(11);
        p2.setInstructor(instructor);
        p2.setCurrency("USD");
        p2.setGatewayReference("REF-P2");
        p2.setDisputeActive(false);
        p2.setStatus("pending");
        p2.setEarningIdList(List.of(402));
        p2.setPayoutDate(LocalDateTime.now());

        Course course = new Course();
        course.setTitle("Course A");
        Payment payDisputed = new Payment();
        payDisputed.setOrderId("ORD-402");
        payDisputed.setStatus("disputed");
        payDisputed.setCurrency(null);

        InstructorEarning e401 = new InstructorEarning();
        e401.setId(401);
        e401.setPayoutStatus("paid");
        e401.setCourse(null);

        InstructorEarning e402 = new InstructorEarning();
        e402.setId(402);
        e402.setInstructor(instructor);
        e402.setCourse(course);
        e402.setPayment(payDisputed);
        e402.setPayoutStatus("halted");

        // Uncovered trackable earnings: paid, disputed_paid, halted, and untracked
        InstructorEarning ePaid = new InstructorEarning();
        ePaid.setId(403);
        ePaid.setPayoutStatus("paid");
        ePaid.setNetInstructorEarning(BigDecimal.TEN);
        ePaid.setCreatedAt(LocalDateTime.now());
        ePaid.setCourse(course);

        InstructorEarning eDisputedPaid = new InstructorEarning();
        eDisputedPaid.setId(404);
        eDisputedPaid.setPayoutStatus("disputed_paid");
        eDisputedPaid.setNetInstructorEarning(BigDecimal.TEN);

        InstructorEarning eUntracked = new InstructorEarning();
        eUntracked.setId(405);
        eUntracked.setPayoutStatus("unpaid");

        when(payoutRepository.findAllOrderByPayoutDateDesc()).thenReturn(List.of(p1, p2));
        when(earningRepository.findAll()).thenReturn(Arrays.asList(e401, e402, ePaid, eDisputedPaid, eUntracked));
        when(earningRepository.findAllById(anyCollection())).thenReturn(Arrays.asList(e401, e402));

        // Legacy audit rows: wrong instructor, duplicate ref, null ref/eventId, valid row
        Map<String, Object> audit1 = new HashMap<>();
        audit1.put("instructorId", 10);
        audit1.put("reference", "REF-P2"); // duplicate of p2
        Map<String, Object> audit2 = new HashMap<>();
        audit2.put("instructorId", 20);
        audit2.put("reference", "   ");
        audit2.put("eventId", null);
        when(paymentAuditService.list("payout.settled")).thenReturn(Arrays.asList(audit1, audit2));
        when(paymentAuditService.list("payout.hold")).thenReturn(Collections.emptyList());
        when(paymentAuditService.list("chargeback.opened")).thenReturn(Collections.emptyList());
        when(earningRepository.summarize(null)).thenReturn(null);
        when(userRepository.findById(20)).thenReturn(Optional.empty());

        PayoutHistoryResponse res = service.getPayoutHistory(admin, null, "   ", null, null, null, 0, 10);
        assertEquals(5, res.getTotalElements());
        assertEquals(BigDecimal.ZERO.setScale(2), res.getSummary().getAvailableUnpaidBalance());

        // Scoped instructor filter skips audit2 (instructorId=20)
        when(payoutRepository.findByInstructorIdOrderByPayoutDateDesc(10)).thenReturn(List.of(p2));
        when(earningRepository.findByInstructorIdOrderByCreatedAtDesc(10)).thenReturn(List.of(e402));
        PayoutHistoryResponse scoped = service.getPayoutHistory(instructor, 10, "ALL", null, null, null, 0, 10);
        assertEquals(1, scoped.getTotalElements());
    }

    @Test
    void getPayoutDetail_timelineMatchingBranches() {
        InstructorPayout p = new InstructorPayout();
        p.setId(50);
        p.setInstructor(instructor);
        p.setGatewayReference("REF-50");
        p.setStatus("successful");
        p.setEarningIdList(List.of(501));

        Payment pay = new Payment();
        pay.setOrderId(null);
        InstructorEarning e = new InstructorEarning();
        e.setId(501);
        e.setPayment(pay);
        e.setInstructor(instructor);

        when(payoutRepository.findByInstructorIdOrderByPayoutDateDesc(10)).thenReturn(List.of(p));
        when(earningRepository.findByInstructorIdOrderByCreatedAtDesc(10)).thenReturn(List.of(e));
        when(earningRepository.findAllById(any())).thenReturn(List.of(e));
        when(paymentAuditService.list(anyString())).thenReturn(Collections.emptyList());

        WebhookEvent evByEventId = new WebhookEvent();
        evByEventId.setEventId("REF-50");
        evByEventId.setEventType("payout.settled");

        WebhookEvent evByPayloadRef = new WebhookEvent();
        evByPayloadRef.setEventId("e2");
        evByPayloadRef.setEventType("payout.pending");
        evByPayloadRef.setPayload("{\"payout_reference\":\"REF-50\"}");

        WebhookEvent evBySnakeEarning = new WebhookEvent();
        evBySnakeEarning.setEventId("e3");
        evBySnakeEarning.setEventType("payout.processing");
        evBySnakeEarning.setPayload("{\"earning_id\":501}");

        WebhookEvent evByCamelEarning = new WebhookEvent();
        evByCamelEarning.setEventId("e4");
        evByCamelEarning.setEventType("payout.successful");
        evByCamelEarning.setPayload("{\"earningId\":501}");

        when(webhookEventRepository.findByEventTypeInOrderByProcessedAtDesc(anyList()))
                .thenReturn(Arrays.asList(evByEventId, evByPayloadRef, evBySnakeEarning, evByCamelEarning));

        PayoutDetailResponse detail = service.getPayoutDetail(instructor, "REF-50");
        assertEquals(4, detail.getTimeline().size());
    }
}
