package com.olp.service;

import com.olp.dto.QuestionAnswerSubmission;
import com.olp.dto.QuestionEvaluationResult;
import com.olp.dto.QuizAttemptResponse;
import com.olp.dto.QuizEvaluationSummary;
import com.olp.dto.QuizSettingsResponse;
import com.olp.dto.QuizSubmissionRequest;
import com.olp.entity.*;
import com.olp.exception.QuizAttemptExpiredException;
import com.olp.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class QuizAttemptServiceBatch47Test {

        @Mock
        private QuizRepository quizRepository;

        @Mock
        private QuestionRepository questionRepository;

        @Mock
        private QuizQuestionRepository quizQuestionRepository;

        @Mock
        private QuizAttemptRepository quizAttemptRepository;

        @Mock
        private EnrollmentRepository enrollmentRepository;

        @Mock
        private CourseRepository courseRepository;

        @Mock
        private CourseModuleRepository courseModuleRepository;

        @Mock
        private LessonRepository lessonRepository;

        @Mock
        private CourseInstructorRepository courseInstructorRepository;

        @Mock
        private UserRepository userRepository;

        @Mock
        private QuizAttemptAnswerRepository quizAttemptAnswerRepository;

        private QuizService quizService;
        private QuizAttemptService attemptService;

        private User instructor;
        private User enrolledStudent;
        private User unenrolledStudent;
        private Course course;
        private Quiz publishedQuiz;
        private Quiz draftQuiz;

        private final ZoneId zone = ZoneId.systemDefault();
        private final LocalDateTime baseTime = LocalDateTime.of(2026, 11, 12, 10, 0, 0);

        @BeforeEach
        void setUp() {
                quizService = new QuizService(
                                quizRepository, questionRepository, quizQuestionRepository,
                                courseRepository, courseModuleRepository, lessonRepository,
                                courseInstructorRepository, userRepository);
                attemptService = new QuizAttemptService(
                                quizRepository, quizQuestionRepository, quizAttemptRepository,
                                enrollmentRepository, userRepository, quizService,
                                new AutoGradingService(), quizAttemptAnswerRepository);

                setServerTime(baseTime);

                instructor = new User("Dr. Owner", "owner@olp.com", "hash", "instructor", "active");
                instructor.setId(1);

                enrolledStudent = new User("Alice", "alice@olp.com", "hash", "student", "active");
                enrolledStudent.setId(3);

                unenrolledStudent = new User("Bob", "bob@olp.com", "hash", "student", "active");
                unenrolledStudent.setId(4);

                course = new Course(instructor, "Web Dev", "Desc", CourseStatus.PUBLISHED);
                course.setId(10);

                publishedQuiz = new Quiz(course, null, null, instructor, "Midterm Quiz", "Desc", null,
                                QuizStatus.PUBLISHED);
                publishedQuiz.setId(100);
                publishedQuiz.setTimeLimitMinutes(30);
                publishedQuiz.setMaxAttempts(2);
                publishedQuiz.setTotalMarks(new BigDecimal("10.00"));
                publishedQuiz.setAvailableFrom(LocalDateTime.of(2026, 11, 12, 9, 0, 0));
                publishedQuiz.setAvailableUntil(LocalDateTime.of(2026, 11, 12, 12, 0, 0));

                draftQuiz = new Quiz(course, null, null, instructor, "Draft Quiz", "Desc", null, QuizStatus.DRAFT);
                draftQuiz.setId(101);
        }

        private void setServerTime(LocalDateTime dateTime) {
                Clock fixed = Clock.fixed(dateTime.atZone(zone).toInstant(), zone);
                quizService.setClock(fixed);
                attemptService.setClock(fixed);
        }


    @Test void quizListRequiresCourseAndEnrollment() {
        assertThrows(IllegalArgumentException.class, () -> attemptService.getStudentCourseQuizzes(enrolledStudent, null));
        assertThrows(AccessDeniedException.class, () -> attemptService.getStudentCourseQuizzes(unenrolledStudent, 10));
    }
    @Test void quizListForEnrolledStudentCanBeEmpty() {
        when(enrollmentRepository.existsByStudentIdAndCourseId(3, 10)).thenReturn(true);
        assertTrue(attemptService.getStudentCourseQuizzes(enrolledStudent, 10).isEmpty());
        verify(quizRepository).findByCourseIdAndStatusOrderByCreatedAtDesc(10, QuizStatus.PUBLISHED);
    }
    @Test void answerRequiresQuestionId() {
        assertThrows(IllegalArgumentException.class, () -> attemptService.saveAttemptAnswer(enrolledStudent, 100, 1, null));
        assertThrows(IllegalArgumentException.class, () -> attemptService.saveAttemptAnswer(enrolledStudent, 100, 1, new com.olp.dto.SaveAnswerRequest()));
        verifyNoInteractions(quizAttemptAnswerRepository);
    }
    @Test void timerUsesEarlierDeadlineAndSupportsNoLimit() {
        publishedQuiz.setAvailableUntil(baseTime.plusMinutes(5));
        assertEquals(baseTime.plusMinutes(5), attemptService.computeExpiresAt(publishedQuiz, baseTime));
        publishedQuiz.setTimeLimitMinutes(null);
        assertEquals(baseTime.plusMinutes(5), attemptService.computeExpiresAt(publishedQuiz, baseTime));
        publishedQuiz.setAvailableUntil(null);
        assertNull(attemptService.computeExpiresAt(publishedQuiz, baseTime));
    }
    @Test void questionsRejectSubmittedAttempt() {
        QuizAttempt attempt = new QuizAttempt(publishedQuiz, enrolledStudent, 1, baseTime, baseTime.plusMinutes(30));
        attempt.setStatus(QuizAttemptStatus.SUBMITTED);
        when(quizAttemptRepository.findByIdAndQuizId(1, 100)).thenReturn(Optional.of(attempt));
        assertThrows(IllegalStateException.class, () -> attemptService.getAttemptQuestions(enrolledStudent, 100, 1));
    }
    @Test void expiredAttemptCannotSaveAnswer() {
        QuizAttempt attempt = new QuizAttempt(publishedQuiz, enrolledStudent, 1, baseTime.minusHours(1), baseTime.minusMinutes(1));
        attempt.setStatus(QuizAttemptStatus.IN_PROGRESS);
        when(quizAttemptRepository.findByIdAndQuizId(1, 100)).thenReturn(Optional.of(attempt));
        com.olp.dto.SaveAnswerRequest request = new com.olp.dto.SaveAnswerRequest();
        request.setQuestionId(9);
        assertThrows(QuizAttemptExpiredException.class, () -> attemptService.saveAttemptAnswer(enrolledStudent, 100, 1, request));
        assertEquals(QuizAttemptStatus.EXPIRED, attempt.getStatus());
        verify(quizAttemptRepository).save(attempt);
    }

}
