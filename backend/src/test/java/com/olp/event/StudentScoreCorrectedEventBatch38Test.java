package com.olp.event;

import com.olp.entity.AssessmentType;
import com.olp.entity.QuestionCorrectionPolicy;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;

class StudentScoreCorrectedEventBatch38Test {
    @Test void preservesAllCorrectionDetails() {
        Object source = new Object();
        LocalDateTime date = LocalDateTime.of(2026, 1, 2, 10, 30);
        BigDecimal oldScore = new BigDecimal("70.50");
        BigDecimal newScore = new BigDecimal("75.50");
        StudentScoreCorrectedEvent event = new StudentScoreCorrectedEvent(source, 1, 2,
                AssessmentType.EXAM, 3, "Final exam", 4, oldScore, newScore,
                QuestionCorrectionPolicy.AWARD_FULL_MARKS, true, date);
        assertSame(source, event.getSource());
        assertEquals(1, event.getStudentId());
        assertEquals(2, event.getCourseId());
        assertEquals(AssessmentType.EXAM, event.getAssessmentType());
        assertEquals(3, event.getAssessmentId());
        assertEquals("Final exam", event.getAssessmentTitle());
        assertEquals(4, event.getAttemptId());
        assertEquals(oldScore, event.getOldScore());
        assertEquals(newScore, event.getNewScore());
        assertEquals(QuestionCorrectionPolicy.AWARD_FULL_MARKS, event.getPolicy());
        assertTrue(event.isCertificateEligible());
        assertEquals(date, event.getCorrectedAt());
    }
    @Test void preservesIneligibleCertificateStatus() {
        StudentScoreCorrectedEvent event = new StudentScoreCorrectedEvent(this, 1, 2,
                AssessmentType.QUIZ, 3, "Quiz", 4, BigDecimal.ONE, BigDecimal.TEN,
                QuestionCorrectionPolicy.DROP_AND_RESCALE, false, LocalDateTime.of(2026, 1, 2, 10, 30));
        assertFalse(event.isCertificateEligible());
    }
}
