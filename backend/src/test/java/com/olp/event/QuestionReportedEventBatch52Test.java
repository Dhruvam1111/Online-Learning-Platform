package com.olp.event;

import com.olp.entity.AssessmentType;
import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;

class QuestionReportedEventBatch52Test {
    @Test void preservesEventPayload() {
        Object source = new Object();
        LocalDateTime at = LocalDateTime.of(2026, 1, 1, 12, 0);
        var event = new QuestionReportedEvent(source, 1, AssessmentType.EXAM, 2, 3, 4, 5, "Ambiguous", 6, at);
        assertSame(source, event.getSource());
        assertEquals(1, event.getReportedQuestionId());
        assertEquals(AssessmentType.EXAM, event.getAssessmentType());
        assertEquals(2, event.getAssessmentId());
        assertEquals(3, event.getQuestionId());
        assertEquals(4, event.getCourseId());
        assertEquals(5, event.getStudentId());
        assertEquals("Ambiguous", event.getReason());
        assertEquals(6, event.getReportCount());
        assertEquals(at, event.getReportedAt());
    }
}
