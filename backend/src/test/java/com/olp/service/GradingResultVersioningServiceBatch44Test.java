package com.olp.service;

import com.olp.dto.GradeOverrideRequest;
import com.olp.dto.GradeOverrideResponse;
import com.olp.dto.GradingResultVersionResponse;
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
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit Test Suite for FR-I32: Override Grades with Justification and Result Versioning (DR-01, DR-ED04).
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GradingResultVersioningServiceBatch44Test {

    @Mock
    private GradingResultVersionRepository gradingResultVersionRepository;
    @Mock
    private QuizAttemptAnswerRepository quizAttemptAnswerRepository;
    @Mock
    private QuizAttemptRepository quizAttemptRepository;
    @Mock
    private CourseRepository courseRepository;
    @Mock
    private CourseInstructorRepository courseInstructorRepository;
    @Mock
    private UserRepository userRepository;

    private GradingResultVersioningService versioningService;

    private User instructor;
    private User otherInstructor;
    private User student;
    private Course course;
    private Quiz quiz;
    private QuizAttempt attempt;
    private Question question;
    private QuizAttemptAnswer answer;

    @BeforeEach
    void setUp() {
        versioningService = new GradingResultVersioningService(
                gradingResultVersionRepository,
                quizAttemptAnswerRepository,
                quizAttemptRepository,
                courseRepository,
                courseInstructorRepository,
                userRepository
        );

        instructor = new User("Prof. Smith", "smith@olp.com", "hash", "instructor", "active");
        instructor.setId(10);

        otherInstructor = new User("Dr. Brown", "brown@olp.com", "hash", "instructor", "active");
        otherInstructor.setId(20);

        student = new User("Alice", "alice@olp.com", "hash", "student", "active");
        student.setId(100);

        course = new Course(instructor, "CS101", "Computer Science 101", CourseStatus.PUBLISHED);
        course.setId(1);
        course.setDeleted(false);

        quiz = new Quiz(course, null, null, instructor, "Midterm Exam", "Midterm exam", null, QuizStatus.PUBLISHED);
        quiz.setId(200);
        quiz.setTotalMarks(BigDecimal.valueOf(100.0));
        quiz.setPassingMarks(BigDecimal.valueOf(70.0));
        quiz.setTimeLimitMinutes(60);

        LocalDateTime now = LocalDateTime.now();
        attempt = new QuizAttempt(quiz, student, 1, now.minusMinutes(45), now.minusMinutes(15));
        attempt.setId(300);
        attempt.setStatus(QuizAttemptStatus.SUBMITTED);
        attempt.setObtainedMarks(BigDecimal.valueOf(10.0));

        question = new Question(course, instructor, "Explain encapsulation", QuestionType.DESCRIPTIVE,
                null, null, BigDecimal.valueOf(20.0), BigDecimal.ZERO, BigDecimal.ZERO, "Rubric", true);
        question.setId(400);

        answer = new QuizAttemptAnswer(attempt, question, "Encapsulation bundles data and methods.",
                BigDecimal.valueOf(10.0), BigDecimal.valueOf(20.0), EvaluationStatus.PARTIALLY_CORRECT, "Initial feedback", now);
        answer.setId(500);

        when(gradingResultVersionRepository.save(any(GradingResultVersion.class))).thenAnswer(inv -> inv.getArgument(0));
        when(quizAttemptAnswerRepository.save(any(QuizAttemptAnswer.class))).thenAnswer(inv -> inv.getArgument(0));
        when(quizAttemptRepository.save(any(QuizAttempt.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    // =========================================================================
    // 1. Answer-Level Grade Override Tests (FR-I32)
    // =========================================================================



    @Test void attemptHistoryReturnsEmptyForOwner() {
        when(quizAttemptRepository.findById(300)).thenReturn(Optional.of(attempt));
        when(gradingResultVersionRepository.findByAttemptIdOrderByVersionNumberAsc(300)).thenReturn(List.of());
        assertTrue(versioningService.getAttemptVersionHistory(instructor,300).isEmpty());
        verify(gradingResultVersionRepository).findByAttemptIdOrderByVersionNumberAsc(300);
    }
    @Test void attemptHistoryRejectsNullAndMissingId() {
        assertThrows(IllegalArgumentException.class,()->versioningService.getAttemptVersionHistory(instructor,null));
        when(quizAttemptRepository.findById(999)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,()->versioningService.getAttemptVersionHistory(instructor,999));
    }
    @Test void recordVersionDefaultsMissingMarksAndTrimsReason() {
        when(gradingResultVersionRepository.countByAttemptIdAndAnswerIsNull(300)).thenReturn(2);
        var v = versioningService.recordVersion(attempt,null,null,null,null,"  corrected  ",instructor,"OLD","NEW");
        assertEquals(3,v.getVersionNumber()); assertEquals(BigDecimal.ZERO,v.getPreviousMarks());
        assertEquals(BigDecimal.ZERO,v.getNewMarks()); assertEquals(BigDecimal.ZERO,v.getMaxMarks()); assertEquals("corrected",v.getJustification());
    }
    @Test void recordVersionRejectsBlankJustification() {
        assertThrows(IllegalArgumentException.class,()->versioningService.recordVersion(attempt,answer,BigDecimal.ZERO,BigDecimal.ONE,BigDecimal.TEN,"  ",instructor,"OLD","NEW"));
        verify(gradingResultVersionRepository,never()).save(any());
    }
    @Test void recalculateIgnoresNullAndUnscoredAnswers() {
        versioningService.recalculateAttemptScore(null);
        QuizAttempt noId = mock(QuizAttempt.class); versioningService.recalculateAttemptScore(noId);
        answer.setEvaluationStatus(EvaluationStatus.PUBLISHED); answer.setAwardedMarks(null);
        when(quizAttemptAnswerRepository.findByAttemptId(300)).thenReturn(List.of(answer));
        versioningService.recalculateAttemptScore(attempt);
        assertEquals(0,attempt.getObtainedMarks().compareTo(BigDecimal.ZERO));
        assertTrue(attempt.getIsPublished()); verify(quizAttemptRepository).save(attempt);
    }
    @Test void missingCourseAssociationIsDenied() {
        assertThrows(AccessDeniedException.class,()->versioningService.verifyCourseAssociation(null,instructor));
        assertThrows(AccessDeniedException.class,()->versioningService.verifyCourseAssociation(course,null));
    }

}
