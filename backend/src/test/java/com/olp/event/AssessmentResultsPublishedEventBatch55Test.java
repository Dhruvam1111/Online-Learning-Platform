package com.olp.event;

import com.olp.entity.AssessmentType;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AssessmentResultsPublishedEventBatch55Test {
    @Test void preservesPublishedAssessmentPayload() {
        Object source = new Object();
        LocalDateTime published = LocalDateTime.of(2026, 11, 20, 10, 30);
        var event = new AssessmentResultsPublishedEvent(source, AssessmentType.EXAM,
                12, "Final exam", 3, 25, published);
        assertSame(source, event.getSource());
        assertEquals(AssessmentType.EXAM, event.getAssessmentType());
        assertEquals(Integer.valueOf(12), event.getAssessmentId());
        assertEquals("Final exam", event.getTitle());
        assertEquals(Integer.valueOf(3), event.getCourseId());
        assertEquals(25, event.getStudentCount());
        assertEquals(published, event.getPublishedAt());
    }
}
