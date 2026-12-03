package com.olp.service;

import com.olp.dto.AnswerFeedbackRequest;
import com.olp.dto.AnswerFeedbackResponse;
import com.olp.dto.DescriptiveSubmissionResponse;
import com.olp.dto.GradeSubmissionRequest;
import com.olp.dto.GradeSubmissionResponse;
import com.olp.dto.PageResponse;
import com.olp.dto.PublishResultResponse;
import com.olp.dto.SubmissionFeedbackRequest;
import com.olp.dto.SubmissionFeedbackResponse;
import com.olp.entity.*;
import com.olp.exception.InvalidCredentialsException;
import com.olp.exception.ResourceNotFoundException;
import com.olp.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit Test Suite for FR-I30: Grade Descriptive Submissions.
 * Tests grading queue ordering, filtering, authorization (DR-05),
 * marks bounds validation, EVALUATED_UNPUBLISHED status handling,
 * and result publishing workflows.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DescriptiveGradingServiceBatch48Test {

    @Mock
    private QuizAttemptAnswerRepository quizAttemptAnswerRepository;
    @Mock
    private QuizAttemptRepository quizAttemptRepository;
    @Mock
    private QuizRepository quizRepository;
    @Mock
    private CourseRepository courseRepository;
    @Mock
    private CourseInstructorRepository courseInstructorRepository;
    @Mock
    private UserRepository userRepository;

    private DescriptiveGradingService gradingService;

    private User instructor;
    private User otherInstructor;
    private User admin;
    private User student;
    private Course course;
    private Quiz quiz;
    private QuizAttempt attempt;
    private Question question;
    private QuizAttemptAnswer answer;

    @BeforeEach
    void setUp() {
        gradingService = new DescriptiveGradingService(
                quizAttemptAnswerRepository,
                quizAttemptRepository,
                quizRepository,
                courseRepository,
                courseInstructorRepository,
                userRepository
        );

        instructor = new User("Dr. Turing", "turing@olp.com", "hash", "instructor", "active");
        instructor.setId(10);

        otherInstructor = new User("Dr. Lovelace", "lovelace@olp.com", "hash", "instructor", "active");
        otherInstructor.setId(20);

        admin = new User("System Admin", "admin@olp.com", "hash", "admin", "active");
        admin.setId(1);

        student = new User("Alice Learner", "alice@olp.com", "hash", "student", "active");
        student.setId(100);

        course = new Course(instructor, "Advanced Algorithms", "Deep dive into algorithms", CourseStatus.PUBLISHED);
        course.setId(50);
        course.setDeleted(false);

        quiz = new Quiz(course, null, null, instructor, "Midterm Exam", "Midterm descriptive exam", null, QuizStatus.PUBLISHED);
        quiz.setId(200);
        quiz.setTotalMarks(BigDecimal.valueOf(100.0));
        quiz.setPassingMarks(BigDecimal.valueOf(50.0));
        quiz.setTimeLimitMinutes(60);

        attempt = new QuizAttempt(quiz, student, 1, LocalDateTime.now().minusHours(2), LocalDateTime.now().minusHours(1));
        attempt.setId(300);
        attempt.setStatus(QuizAttemptStatus.SUBMITTED);
        attempt.setObtainedMarks(BigDecimal.ZERO);

        question = new Question(course, instructor, "Explain Dijkstra's Algorithm", QuestionType.DESCRIPTIVE,
                null, null, BigDecimal.valueOf(20.0), BigDecimal.ZERO, BigDecimal.ZERO, "Rubric detail", true);
        question.setId(400);

        answer = new QuizAttemptAnswer(attempt, question, "Dijkstra finds shortest path using priority queue",
                BigDecimal.ZERO, BigDecimal.valueOf(20.0), EvaluationStatus.MANUAL_GRADING_REQUIRED,
                null, LocalDateTime.now().minusMinutes(45));
        answer.setId(500);

        when(courseRepository.findById(50)).thenReturn(Optional.of(course));
        when(courseRepository.findByInstructorIdOrderByIdAsc(10)).thenReturn(List.of(course));
        when(courseInstructorRepository.findByInstructorId(10)).thenReturn(Collections.emptyList());
        when(quizRepository.findByIdWithDetails(200)).thenReturn(Optional.of(quiz));
        when(quizAttemptAnswerRepository.findByIdWithDetails(500)).thenReturn(Optional.of(answer));
        when(quizAttemptAnswerRepository.save(any(QuizAttemptAnswer.class))).thenAnswer(inv -> inv.getArgument(0));
        when(quizAttemptRepository.save(any(QuizAttempt.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    // =========================================================================
    // 1. Grading Queue Tests
    // =========================================================================


    @Test void submissionDetailsRequiresIdAndExistingAnswer() {
        assertThrows(IllegalArgumentException.class, () -> gradingService.getSubmissionDetails(instructor, null));
        assertThrows(ResourceNotFoundException.class, () -> gradingService.getSubmissionDetails(instructor, 999));
    }
    @Test void detailsReturnsAssociatedAnswer() {
        assertNotNull(gradingService.getSubmissionDetails(instructor, 500));
        verify(quizAttemptAnswerRepository).findByIdWithDetails(500);
    }
    @Test void emptyCourseSetReturnsEmptyQueue() {
        when(courseRepository.findByInstructorIdOrderByIdAsc(20)).thenReturn(List.of());
        when(courseInstructorRepository.findByInstructorId(20)).thenReturn(List.of());
        assertNotNull(gradingService.getGradingQueuePaged(otherInstructor, null, null, null, 0, 10));
        verify(quizAttemptAnswerRepository, never()).findDescriptiveGradingQueuePaged(anySet(), any(), any(), any(), any());
    }
    @Test void invalidGradingStatusRejected() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> gradingService.getGradingQueuePaged(instructor, 50, null, "invalid", 0, 10));
        assertTrue(ex.getMessage().contains("Invalid grading status"));
    }
    @Test void feedbackRequiresUserAndAttemptId() {
        assertThrows(InvalidCredentialsException.class, () -> gradingService.getSubmissionFeedback(null, 300));
        assertThrows(IllegalArgumentException.class, () -> gradingService.getSubmissionFeedback(instructor, null));
    }
    @Test void nullAttemptRecalculationDoesNothing() {
        gradingService.recalculateAttemptScore(null);
        verify(quizAttemptRepository, never()).save(any(QuizAttempt.class));
    }
    @Test void absentAnswersResetScoreToZero() {
        attempt.setObtainedMarks(BigDecimal.TEN);
        when(quizAttemptAnswerRepository.findByAttemptId(300)).thenReturn(null);
        gradingService.checkAndUpdateAttemptPublishStatus(attempt);
        assertEquals(BigDecimal.ZERO, attempt.getObtainedMarks());
        verify(quizAttemptRepository).save(attempt);
    }

}
