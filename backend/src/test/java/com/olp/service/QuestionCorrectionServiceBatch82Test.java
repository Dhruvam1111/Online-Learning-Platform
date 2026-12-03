package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.*;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class QuestionCorrectionServiceBatch82Test {
    private final CourseCompletionService completion = mock(CourseCompletionService.class);
    private final QuestionCorrectionService service = new QuestionCorrectionService(null,null,null,null,null,null,null,null,null,null,null,null,null,completion,null);
    private BigDecimal score(BigDecimal old, BigDecimal total, BigDecimal marks, QuestionCorrectionPolicy policy) {
        return ReflectionTestUtils.invokeMethod(service,"calculateNewScore",old,total,marks,policy);
    }
    @Test void droppingAllAvailableMarksPreservesOriginalScore() {
        assertEquals(BigDecimal.ONE,score(BigDecimal.ONE,BigDecimal.TEN,BigDecimal.TEN,QuestionCorrectionPolicy.DROP_AND_RESCALE));
    }
    @Test void awardPolicyHandlesMissingOrZeroTotal() {
        assertEquals(new BigDecimal("3"),score(BigDecimal.ONE,null,new BigDecimal("2"),QuestionCorrectionPolicy.AWARD_FULL_MARKS));
        assertEquals(new BigDecimal("3"),score(BigDecimal.ONE,BigDecimal.ZERO,new BigDecimal("2"),QuestionCorrectionPolicy.AWARD_FULL_MARKS));
    }
    @Test void noCorrectionPolicyPreservesOriginalScore() {
        assertEquals(BigDecimal.ONE,score(BigDecimal.ONE,BigDecimal.TEN,BigDecimal.ONE,null));
    }
    @Test void eligibilityEvaluationFailureReturnsFalse() {
        User student = mock(User.class); Course course = mock(Course.class);
        when(completion.evaluate(student,course)).thenThrow(new IllegalStateException("unavailable"));
        assertEquals(Boolean.FALSE,ReflectionTestUtils.invokeMethod(service,"checkCertificateEligibility",student,course));
    }
}
