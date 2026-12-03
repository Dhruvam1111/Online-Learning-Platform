package com.olp.event;

import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;

class ExamAttemptEscalatedEventBatch54Test {

    @Test
    void eventPreservesAllPayloadFieldsAndSource() {
        Object source = new Object();
        LocalDateTime time = LocalDateTime.of(2026, 12, 2, 10, 0);
        ExamAttemptEscalatedEvent event = new ExamAttemptEscalatedEvent(source, 11, 22, "Networks exam", 33, 44, "Repeated violations", "Review attempt", 55, time);

        assertSame(source, event.getSource());
        assertEquals(11, event.getAttemptId());
        assertEquals(22, event.getExamId());
        assertEquals("Networks exam", event.getExamTitle());
        assertEquals(33, event.getCourseId());
        assertEquals(44, event.getStudentId());
        assertEquals("Repeated violations", event.getReason());
        assertEquals("Review attempt", event.getRecommendation());
        assertEquals(55, event.getEscalatedById());
        assertEquals(time, event.getEscalatedAt());
    }
}
