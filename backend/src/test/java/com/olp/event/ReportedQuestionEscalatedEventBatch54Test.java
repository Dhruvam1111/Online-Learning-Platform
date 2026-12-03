package com.olp.event;

import com.olp.entity.AssessmentType;
import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;

class ReportedQuestionEscalatedEventBatch54Test {

    @Test
    void eventPreservesAllPayloadFieldsAndSource() {
        Object source = new Object();
        LocalDateTime time = LocalDateTime.of(2026, 12, 2, 10, 0);
        ReportedQuestionEscalatedEvent event = new ReportedQuestionEscalatedEvent(source, 11, AssessmentType.EXAM, 22, 33, 44, 5, time.minusDays(2), time);

        assertSame(source, event.getSource());
        assertEquals(11, event.getReportedQuestionId());
        assertEquals(AssessmentType.EXAM, event.getAssessmentType());
        assertEquals(22, event.getAssessmentId());
        assertEquals(33, event.getQuestionId());
        assertEquals(44, event.getCourseId());
        assertEquals(5, event.getReportCount());
        assertEquals(time.minusDays(2), event.getFirstReportedAt());
        assertEquals(time, event.getEscalatedAt());
    }
}
