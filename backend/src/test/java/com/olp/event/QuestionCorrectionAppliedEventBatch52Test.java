package com.olp.event;

import com.olp.entity.AssessmentType;
import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;
import com.olp.entity.QuestionCorrectionPolicy;

class QuestionCorrectionAppliedEventBatch52Test {
    @Test void preservesEventPayload() {
        Object source = new Object();
        LocalDateTime at = LocalDateTime.of(2026, 1, 1, 12, 0);
        var event = new QuestionCorrectionAppliedEvent(source, 1, AssessmentType.QUIZ, 2, 3, 4, QuestionCorrectionPolicy.DROP_AND_RESCALE, 6, 7, at);
        assertSame(source, event.getSource());
        assertEquals(1, event.getReportedQuestionId());
        assertEquals(AssessmentType.QUIZ, event.getAssessmentType());
        assertEquals(2, event.getAssessmentId());
        assertEquals(3, event.getQuestionId());
        assertEquals(4, event.getCourseId());
        assertEquals(QuestionCorrectionPolicy.DROP_AND_RESCALE, event.getPolicy());
        assertEquals(6, event.getAffectedAttemptsCount());
        assertEquals(7, event.getAppliedById());
        assertEquals(at, event.getAppliedAt());
    }
}
