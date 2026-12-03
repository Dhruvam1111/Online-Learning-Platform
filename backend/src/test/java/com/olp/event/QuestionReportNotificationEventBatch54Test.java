package com.olp.event;

import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;

class QuestionReportNotificationEventBatch54Test {

    @Test
    void eventPreservesAllPayloadFieldsAndSource() {
        Object source = new Object();
        LocalDateTime time = LocalDateTime.of(2026, 12, 2, 10, 0);
        QuestionReportNotificationEvent event = new QuestionReportNotificationEvent(source, 11, 22, 33, "Networks", "Routing quiz", "Ambiguous wording", "/review/22", time);

        assertSame(source, event.getSource());
        assertEquals(11, event.getInstructorId());
        assertEquals(22, event.getReportedQuestionId());
        assertEquals(33, event.getCourseId());
        assertEquals("Networks", event.getCourseTitle());
        assertEquals("Routing quiz", event.getAssessmentTitle());
        assertEquals("Ambiguous wording", event.getReason());
        assertEquals("/review/22", event.getReviewLink());
        assertEquals(time, event.getSentAt());
    }
}
