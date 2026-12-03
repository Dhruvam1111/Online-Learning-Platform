package com.olp.event;

import com.olp.entity.AssessmentType;
import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;

class ReportedQuestionReviewedEventBatch52Test {
    @Test void preservesEventPayload() {
        Object source = new Object();
        LocalDateTime at = LocalDateTime.of(2026, 1, 1, 12, 0);
        var event = new ReportedQuestionReviewedEvent(source, 1, AssessmentType.ASSIGNMENT, 2, 3, 4, "RESOLVED", "Reviewed", 7, at, 8L);
        assertSame(source, event.getSource());
        assertEquals(1, event.getReportedQuestionId());
        assertEquals(AssessmentType.ASSIGNMENT, event.getAssessmentType());
        assertEquals(2, event.getAssessmentId());
        assertEquals(3, event.getQuestionId());
        assertEquals(4, event.getCourseId());
        assertEquals("RESOLVED", event.getAction());
        assertEquals("Reviewed", event.getComment());
        assertEquals(7, event.getResolvedById());
        assertEquals(at, event.getResolvedAt());
        assertEquals(8L, event.getAffectedAttemptsCount());
    }
}
