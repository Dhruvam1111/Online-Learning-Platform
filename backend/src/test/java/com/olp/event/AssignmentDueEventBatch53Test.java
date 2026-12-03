package com.olp.event;

import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;

class AssignmentDueEventBatch53Test {

    @Test
    void eventPreservesAllPayloadFieldsAndSource() {
        Object source = new Object();
        LocalDateTime time = LocalDateTime.of(2026, 12, 2, 10, 0);
        AssignmentDueEvent event = new AssignmentDueEvent(source, 11, 22, "Routing assignment", time, 24L);

        assertSame(source, event.getSource());
        assertEquals(11, event.getAssignmentId());
        assertEquals(22, event.getCourseId());
        assertEquals("Routing assignment", event.getTitle());
        assertEquals(time, event.getDeadlineUtc());
        assertEquals(24L, event.getHoursUntilDeadline());
    }
}
