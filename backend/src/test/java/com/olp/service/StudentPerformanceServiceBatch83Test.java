package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StudentPerformanceServiceBatch83Test {

    @Test void missingOrNonpositiveDenominatorsHaveNoPercentage() {
        assertNull(ReflectionTestUtils.invokeMethod(StudentPerformanceService.class, "percent", null, BigDecimal.TEN));
        assertNull(ReflectionTestUtils.invokeMethod(StudentPerformanceService.class, "percent", BigDecimal.ONE, null));
        assertNull(ReflectionTestUtils.invokeMethod(StudentPerformanceService.class, "percent", BigDecimal.ONE, BigDecimal.ZERO));
        assertEquals(Double.valueOf(25.0), ReflectionTestUtils.<Double>invokeMethod(StudentPerformanceService.class, "percent", BigDecimal.ONE, new BigDecimal("4")));
    }
    @Test void incompleteAssessmentAssociationsAreNotVisible() {
        assertEquals(Boolean.FALSE, ReflectionTestUtils.<Boolean>invokeMethod(StudentPerformanceService.class, "visibleExam", (Object)null));
        assertEquals(Boolean.FALSE, ReflectionTestUtils.<Boolean>invokeMethod(StudentPerformanceService.class, "visibleExam", mock(ExamAttempt.class)));
        assertEquals(Boolean.FALSE, ReflectionTestUtils.<Boolean>invokeMethod(StudentPerformanceService.class, "visibleQuiz", (Object)null));
        assertEquals(Boolean.FALSE, ReflectionTestUtils.<Boolean>invokeMethod(StudentPerformanceService.class, "visibleQuiz", mock(QuizAttempt.class)));
        assertEquals(Boolean.FALSE, ReflectionTestUtils.<Boolean>invokeMethod(StudentPerformanceService.class, "visibleAssignment", (Object)null));
        assertEquals(Boolean.FALSE, ReflectionTestUtils.<Boolean>invokeMethod(StudentPerformanceService.class, "visibleAssignment", mock(AssignmentSubmission.class)));
    }
    @Test void publishedDateIsUsedWhenSubmissionDateIsMissing() {
        LocalDateTime date = LocalDateTime.of(2026, 1, 1, 12, 0);
        assertEquals(date, ReflectionTestUtils.<LocalDateTime>invokeMethod(StudentPerformanceService.class, "date", null, date));
    }
    @Test void invalidTopicMarksDoNotCreateAccumulators() {
        Map<String,Object> map = new HashMap<>();
        for (String topic : Arrays.asList(null, " ")) ReflectionTestUtils.invokeMethod(StudentPerformanceService.class, "add", map, topic, BigDecimal.ONE, BigDecimal.TEN);
        ReflectionTestUtils.invokeMethod(StudentPerformanceService.class, "add", map, "Math", null, BigDecimal.TEN);
        ReflectionTestUtils.invokeMethod(StudentPerformanceService.class, "add", map, "Math", BigDecimal.ONE, null);
        ReflectionTestUtils.invokeMethod(StudentPerformanceService.class, "add", map, "Math", BigDecimal.ONE, BigDecimal.ZERO);
        assertTrue(map.isEmpty());
    }
}
