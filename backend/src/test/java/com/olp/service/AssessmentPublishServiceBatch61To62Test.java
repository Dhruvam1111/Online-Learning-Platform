package com.olp.service;

import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.exception.*;
import com.olp.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AssessmentPublishServiceBatch61To62Test {
    private final QuizRepository quizzes=mock(QuizRepository.class);
    private final QuizAttemptRepository qa=mock(QuizAttemptRepository.class);
    private final AssignmentRepository assignments=mock(AssignmentRepository.class);
    private final AssignmentSubmissionRepository submissions=mock(AssignmentSubmissionRepository.class);
    private final ExamRepository exams=mock(ExamRepository.class);
    private final ExamAttemptRepository ea=mock(ExamAttemptRepository.class);
    private final AssessmentPublishService service=new AssessmentPublishService(quizzes,qa,mock(QuizAttemptAnswerRepository.class),assignments,submissions,exams,ea,mock(CourseInstructorRepository.class),mock(UserRepository.class),mock(org.springframework.context.ApplicationEventPublisher.class));
    @Test void missingPublishAndWithholdInputs() {
        assertThrows(IllegalArgumentException.class,()->service.publishResults(null,null,1,null));
        assertThrows(IllegalArgumentException.class,()->service.publishResults(null,AssessmentType.QUIZ,null,null));
        assertThrows(IllegalArgumentException.class,()->service.withholdResults(null,null,1,null));
        assertThrows(IllegalArgumentException.class,()->service.withholdResults(null,AssessmentType.QUIZ,null,null));
    }
    @Test void missingAssessmentsAreReported() {
        when(quizzes.findById(1)).thenReturn(Optional.empty());
        when(assignments.findById(1)).thenReturn(Optional.empty());
        when(exams.findById(1)).thenReturn(Optional.empty());
        for(AssessmentType type:AssessmentType.values()) {
            assertThrows(ResourceNotFoundException.class,()->service.getPublishStatus(null,type,1));
            assertThrows(ResourceNotFoundException.class,()->service.publishResults(null,type,1,null));
            assertThrows(ResourceNotFoundException.class,()->service.withholdResults(null,type,1,null));
        }
    }
    @Test void unauthenticatedPublicationStatusRejected() {
        Exam exam=mock(Exam.class); when(exams.findById(1)).thenReturn(Optional.of(exam));
        assertThrows(InvalidCredentialsException.class,()->service.getPublishStatus(null,AssessmentType.EXAM,1));
    }
    @Test void missingAttemptsAreNotLocked() {
        when(ea.findById(1)).thenReturn(Optional.empty());
        when(qa.findById(1)).thenReturn(Optional.empty());
        when(submissions.findById(1)).thenReturn(Optional.empty());
        for(AssessmentType type:AssessmentType.values()) assertDoesNotThrow(()->service.enforceResultLock(type,1));
        assertDoesNotThrow(()->service.enforceResultLock(AssessmentType.EXAM,null));
    }
    @Test void publishedExamAndAssignmentPreventChanges() {
        ExamAttempt a=mock(ExamAttempt.class); Exam exam=mock(Exam.class);
        when(a.getExam()).thenReturn(exam); when(exam.getResultsPublished()).thenReturn(true); when(ea.findById(1)).thenReturn(Optional.of(a));
        assertThrows(IllegalStateException.class,()->service.enforceResultLock(AssessmentType.EXAM,1));
        AssignmentSubmission s=mock(AssignmentSubmission.class); Assignment assignment=mock(Assignment.class);
        when(s.getAssignment()).thenReturn(assignment); when(assignment.getResultsPublished()).thenReturn(true); when(submissions.findById(1)).thenReturn(Optional.of(s));
        assertThrows(IllegalStateException.class,()->service.enforceResultLock(AssessmentType.ASSIGNMENT,1));
    }
    @Test void publishedQuizPreventsChangesEvenIfAttemptNotLocked() {
        QuizAttempt a=mock(QuizAttempt.class); Quiz quiz=mock(Quiz.class);
        when(a.getQuiz()).thenReturn(quiz); when(quiz.getResultsPublished()).thenReturn(true); when(qa.findById(1)).thenReturn(Optional.of(a));
        assertThrows(IllegalStateException.class,()->service.enforceResultLock(AssessmentType.QUIZ,1));
    }
}
