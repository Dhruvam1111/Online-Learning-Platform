package com.olp.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.olp.dto.PaymentSimulationDtos.RefundQueueResponse;
import com.olp.entity.WebhookEvent;
import com.olp.repository.WebhookEventRepository;
import com.olp.repository.WebhookEventRepository.RefundQueueRow;
import com.olp.repository.WebhookEventRepository.RefundQueueStats;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentAuditServiceTest {
    private WebhookEventRepository events;
    private PaymentAuditService service;

    @BeforeEach
    void setUp() {
        events = mock(WebhookEventRepository.class);
        service = new PaymentAuditService(events);
    }

    @Test
    void newRecordStoresSerializedPayload() throws Exception {
        service.record("e1", "audit", Map.of("amount", 100));
        ArgumentCaptor<WebhookEvent> captor = ArgumentCaptor.forClass(WebhookEvent.class);
        verify(events).save(captor.capture());
        WebhookEvent event = captor.getValue();
        assertEquals("e1", event.getEventId());
        assertEquals("audit", event.getEventType());
        assertEquals(100, new ObjectMapper().readTree(event.getPayload()).get("amount").asInt());
    }

    @Test
    void duplicateRecordIsNotSaved() {
        when(events.existsByEventId("e1")).thenReturn(true);
        service.record("e1", "audit", Map.of("amount", 100));
        verify(events, never()).save(any(WebhookEvent.class));
        assertTrue(service.exists("e1"));
        assertFalse(service.exists("other"));
    }

    public static class BrokenPayload {
        public String getValue() { throw new IllegalStateException("Cannot serialize"); }
    }

    @Test
    void serializationFailureIsReported() {
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> service.record("e1", "audit", Map.of("bad", new BrokenPayload())));
        assertEquals("Cannot record financial audit", ex.getMessage());
        verify(events, never()).save(any(WebhookEvent.class));
    }

    @Test
    void getAndListDecodeRecordsIncludingMissingTimestamp() {
        LocalDateTime time = LocalDateTime.of(2026, 1, 1, 10, 0);
        WebhookEvent first = new WebhookEvent("e1", "audit", "{\"amount\":100}");
        first.setProcessedAt(time);
        WebhookEvent second = new WebhookEvent("e2", "audit", "{}");
        second.setProcessedAt(null);
        when(events.findByEventId("e1")).thenReturn(Optional.of(first));
        when(events.findByEventType("audit")).thenReturn(List.of(first, second));
        Map<String, Object> data = service.get("e1");
        assertEquals(100, data.get("amount"));
        assertEquals("e1", data.get("eventId"));
        assertEquals(time.toString(), data.get("recordedAt"));
        List<Map<String, Object>> list = service.list("audit");
        assertEquals(2, list.size());
        assertEquals("e2", list.get(1).get("eventId"));
        assertNull(list.get(1).get("recordedAt"));
    }

    @Test
    void missingRecordIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> service.get("missing"));
    }

    @Test
    void malformedJsonIsRejected() {
        WebhookEvent event = new WebhookEvent("bad", "audit", "not json");
        when(events.findByEventId("bad")).thenReturn(Optional.of(event));
        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> service.get("bad"));
        assertEquals("Invalid financial audit record", ex.getMessage());
    }

    @Test
    void refundQueueMapsPendingAndDecidedRecords() {
        LocalDateTime time = LocalDateTime.of(2026, 1, 1, 10, 0);
        RefundQueueRow pending = mock(RefundQueueRow.class);
        when(pending.getEventId()).thenReturn("e1");
        when(pending.getRequestPayload()).thenReturn("{\"amount\":100}");
        when(pending.getRequestedAt()).thenReturn(time);
        when(pending.getStudentName()).thenReturn("Student");
        when(pending.getStudentEmail()).thenReturn("student@example.com");
        when(pending.getCourseTitle()).thenReturn("Java");
        RefundQueueRow decided = mock(RefundQueueRow.class);
        when(decided.getEventId()).thenReturn("e2");
        when(decided.getRequestPayload()).thenReturn("{}");
        when(decided.getDecisionPayload()).thenReturn("{\"decision\":\"approved\"}");
        when(decided.getDecidedAt()).thenReturn(time);
        RefundQueueStats stats = mock(RefundQueueStats.class);
        when(stats.getPendingCount()).thenReturn(1L);
        when(stats.getOldestPendingAt()).thenReturn(time);
        PageRequest page = PageRequest.of(0, 10);
        when(events.findRefundQueue("history", "", page))
                .thenReturn(new PageImpl<>(List.of(pending, decided), page, 2));
        when(events.getRefundQueueStats()).thenReturn(stats);
        RefundQueueResponse result = service.refundQueue("history", "", 0, 10);
        assertEquals(1, result.totalPages());
        assertEquals(1L, result.pendingCount());
        assertEquals(time, result.oldestPendingAt());
        assertEquals("pending", result.content().get(0).get("status"));
        assertEquals("Student", result.content().get(0).get("studentName"));
        assertEquals("approved", result.content().get(1).get("status"));
        assertTrue(result.content().get(1).get("decisionRecord") instanceof Map);
    }
}
