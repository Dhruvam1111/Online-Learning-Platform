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

class AssessmentPublishServiceBatch86Test {

    private final AssignmentSubmissionRepository submissions=mock(AssignmentSubmissionRepository.class);
    private final QuizAttemptRepository attempts=mock(QuizAttemptRepository.class);
    private final AssessmentPublishService service=new AssessmentPublishService(null,attempts,null,null,submissions,null,null,null,null,null);
    @Test void publishedAssignmentCannotBeEditedEvenWhenSubmissionIsNotLocked(){AssignmentSubmission sub=mock(AssignmentSubmission.class);Assignment assignment=mock(Assignment.class);when(sub.getIsLocked()).thenReturn(false);when(sub.getAssignment()).thenReturn(assignment);when(assignment.getResultsPublished()).thenReturn(true);when(submissions.findById(1)).thenReturn(Optional.of(sub));assertThrows(IllegalStateException.class,()->service.enforceResultLock(AssessmentType.ASSIGNMENT,1));}
    @Test void publishedQuizCannotBeEditedEvenWhenAttemptIsNotLocked(){QuizAttempt attempt=mock(QuizAttempt.class);Quiz quiz=mock(Quiz.class);when(attempt.getIsLocked()).thenReturn(false);when(attempt.getQuiz()).thenReturn(quiz);when(quiz.getResultsPublished()).thenReturn(true);when(attempts.findById(1)).thenReturn(Optional.of(attempt));assertThrows(IllegalStateException.class,()->service.enforceResultLock(AssessmentType.QUIZ,1));}
}
