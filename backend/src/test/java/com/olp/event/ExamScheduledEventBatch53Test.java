package com.olp.event;

import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;

class ExamScheduledEventBatch53Test {

    @Test
    void eventPreservesAllPayloadFieldsAndSource() {
        Object source = new Object();
        LocalDateTime time = LocalDateTime.of(2026, 12, 2, 10, 0);
        ExamScheduledEvent event = new ExamScheduledEvent(source, 11, 22, "Networks exam", time, time.plusHours(2), 60);

        assertSame(source, event.getSource());
        assertEquals(11, event.getExamId());
        assertEquals(22, event.getCourseId());
        assertEquals("Networks exam", event.getTitle());
        assertEquals(time, event.getStartWindowUtc());
        assertEquals(time.plusHours(2), event.getEndWindowUtc());
        assertEquals(60, event.getDurationMinutes());
    }
}
