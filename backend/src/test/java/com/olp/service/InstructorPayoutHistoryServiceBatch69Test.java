package com.olp.service;
import com.olp.dto.PayoutHistoryItemDto;
import com.olp.entity.User;
import com.olp.entity.WebhookEvent;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class InstructorPayoutHistoryServiceBatch69Test {
    private final InstructorPayoutHistoryService service = new InstructorPayoutHistoryService(null,null,null,null,null);
    private User owner() { User u = new User("Teacher","teacher@example.test","hash","instructor"); u.setId(7); return u; }
    @Test void cannotReadAnotherInstructorsHistory() {
        assertThrows(AccessDeniedException.class, () -> service.getPayoutHistory(owner(),8,"ALL",null,null,null,0,10));
    }
    @Test void dateValidationRejectsInvalidEndAndReversedWindow() {
        assertThrows(IllegalArgumentException.class, () -> service.getPayoutHistory(owner(),null,"ALL",null,"invalid",null,0,10));
        assertThrows(IllegalArgumentException.class, () -> service.getPayoutHistory(owner(),null,"ALL","2026-03-02","2026-03-01",null,0,10));
        assertEquals(LocalDateTime.of(2026,3,1,12,30), ReflectionTestUtils.invokeMethod(service,"parseEndDate","2026-03-01T12:30:00"));
        assertNull(ReflectionTestUtils.invokeMethod(service,"parseDateTimeOrNull","invalid"));
        assertEquals(LocalDateTime.of(2026,3,1,12,30), ReflectionTestUtils.invokeMethod(service,"parseDateTimeOrNull","2026-03-01T12:30:00"));
    }
    @Test void numericAuditPayloadsAcceptValidValuesAndRejectInvalidOnes() {
        assertEquals(new BigDecimal("12.50"),ReflectionTestUtils.invokeMethod(InstructorPayoutHistoryService.class,"parseBigDecimal","12.50"));
        assertEquals(BigDecimal.ZERO,ReflectionTestUtils.invokeMethod(InstructorPayoutHistoryService.class,"parseBigDecimal","bad"));
        assertEquals(BigDecimal.ZERO,ReflectionTestUtils.invokeMethod(InstructorPayoutHistoryService.class,"parseBigDecimal",(Object)null));
        assertEquals(List.of(7,8),ReflectionTestUtils.invokeMethod(InstructorPayoutHistoryService.class,"parseIntegerList",Arrays.asList(7L,"8","bad",null)));
        assertEquals(List.of(),ReflectionTestUtils.invokeMethod(InstructorPayoutHistoryService.class,"parseIntegerList","bad"));
    }
    @Test void webhookMatchesReferenceEarningsAndOrder() {
        assertTrue(matches("REF","{}"));
        for (String payload : List.of("{\"gateway_reference\":\"REF\"}","{\"earning_id\":7}","{\"earningId\":7}","{\"earningIds\":[\"7\",8,7]}","{\"orderId\":\"ord\"}")) assertTrue(matches("other",payload),payload);
        for (String payload : Arrays.asList(null," ","{bad","{}","{\"earningIds\":[8]}","{\"order_id\":\"other\"}")) assertFalse(matches("other",payload),String.valueOf(payload));
    }
    private boolean matches(String id,String payload) { return Boolean.TRUE.equals(ReflectionTestUtils.invokeMethod(service,"eventMatchesPayout",new WebhookEvent(id,"payout.failed",payload),"ref",Set.of(7),Set.of("ord"))); }
    @Test void timelineStatusAndDetailsReflectWebhookOutcome() {
        String[][] cases={{"payout.settled","successful"},{"payout.successful","successful"},{"payout.pending","pending"},{"payout.processing","pending"},{"payout.failed","failed"},{"payout.delayed","delayed"},{"payout.hold","held"},{"chargeback.opened","held"},{"payout.release","pending"},{"other","pending"}};
        for(String[] c:cases) assertEquals(c[1],ReflectionTestUtils.invokeMethod(service,"mapTimelineEventStatus",c[0],"{}"));
        assertEquals("pending",ReflectionTestUtils.invokeMethod(service,"mapTimelineEventStatus",null,"{}"));
        assertEquals("successful",ReflectionTestUtils.invokeMethod(service,"mapTimelineEventStatus","chargeback.resolved","{\"outcome\":\"won\"}"));
        assertEquals("failed",ReflectionTestUtils.invokeMethod(service,"mapTimelineEventStatus","chargeback.resolved","{}"));
        assertEquals("manual review",ReflectionTestUtils.invokeMethod(service,"extractTimelineDetail","payout.hold","{\"reason\":\"manual review\"}"));
        assertEquals("Chargeback resolved (unknown)",ReflectionTestUtils.invokeMethod(service,"extractTimelineDetail","chargeback.resolved","{}"));
        assertEquals("Chargeback resolved (won)",ReflectionTestUtils.invokeMethod(service,"extractTimelineDetail","chargeback.resolved","{\"outcome\":\"won\"}"));
        assertEquals("Gateway reported payout failure",ReflectionTestUtils.invokeMethod(service,"extractTimelineDetail","payout.failed","{\"reason\":\" \"}"));
    }
    @Test void searchAndDateFiltersHonorMissingAndBoundaryValues() {
        PayoutHistoryItemDto item = new PayoutHistoryItemDto();
        item.setCourseTitles(List.of("Java Basics"));
        assertTrue(Boolean.TRUE.equals(ReflectionTestUtils.invokeMethod(service,"matchesSearch",item,"java")));
        assertFalse(Boolean.TRUE.equals(ReflectionTestUtils.invokeMethod(service,"matchesSearch",item,"python")));
        LocalDateTime day=LocalDateTime.of(2026,3,1,0,0);
        assertFalse(Boolean.TRUE.equals(ReflectionTestUtils.invokeMethod(service,"matchesDateRange",item,day,null)));
        item.setPayoutDate(day);
        assertTrue(Boolean.TRUE.equals(ReflectionTestUtils.invokeMethod(service,"matchesDateRange",item,day,day)));
        assertFalse(Boolean.TRUE.equals(ReflectionTestUtils.invokeMethod(service,"matchesDateRange",item,day.plusDays(1),null)));
    }
}
