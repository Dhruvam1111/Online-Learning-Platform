package com.olp.event;

import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;

class ContentReleasedEventBatch53Test {

    @Test
    void eventPreservesAllPayloadFieldsAndSource() {
        Object source = new Object();
        LocalDateTime time = LocalDateTime.of(2026, 12, 2, 10, 0);
        ContentReleasedEvent event = new ContentReleasedEvent(source, 11, "MATERIAL", "Routing notes", 22, 33, time);

        assertSame(source, event.getSource());
        assertEquals(11, event.getContentId());
        assertEquals("MATERIAL", event.getContentType());
        assertEquals("Routing notes", event.getTitle());
        assertEquals(22, event.getCourseId());
        assertEquals(33, event.getLessonId());
        assertEquals(time, event.getReleasedAt());
    }
}
