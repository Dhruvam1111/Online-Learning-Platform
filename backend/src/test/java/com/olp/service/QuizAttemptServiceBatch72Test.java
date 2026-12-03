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
class QuizAttemptServiceBatch72Test {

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
@Test void listsExistingAttemptsAndMapsStudentIdentity() {
    QuizAttempt attempt = new QuizAttempt(); attempt.setId(201); attempt.setQuiz(publishedQuiz); attempt.setStudent(enrolledStudent);
    attempt.setAttemptNumber(1); attempt.setStatus(QuizAttemptStatus.IN_PROGRESS); attempt.setStartedAt(baseTime); attempt.setExpiresAt(baseTime.plusMinutes(30));
    when(quizRepository.findByIdWithDetails(100)).thenReturn(Optional.of(publishedQuiz));
    when(enrollmentRepository.existsByStudentIdAndCourseId(3,10)).thenReturn(true);
    when(quizAttemptRepository.findByQuizIdAndStudentIdOrderByAttemptNumberDesc(100,3)).thenReturn(List.of(attempt));
    var result = attemptService.getStudentQuizAttempts(enrolledStudent,100);
    assertEquals(1,result.size()); assertEquals(201,result.get(0).getId()); assertEquals(3,result.get(0).getStudentId());
    assertEquals(1800L,result.get(0).getRemainingSeconds());
}
@Test void rejectsUnknownQuizInAttemptHistory() {
    when(quizRepository.findByIdWithDetails(999)).thenReturn(Optional.empty());
    assertThrows(com.olp.exception.ResourceNotFoundException.class, () -> attemptService.getStudentQuizAttempts(enrolledStudent,999));
    verifyNoInteractions(quizAttemptRepository);
}
@Test void historyRejectsInactiveStudent() {
    enrolledStudent.setAccountStatus("suspended");
    assertThrows(AccessDeniedException.class, () -> attemptService.getStudentQuizAttempts(enrolledStudent,100));
    verifyNoInteractions(quizRepository);
}
@Test void windowEndIsUsedWhenNoTimerExists() {
    publishedQuiz.setTimeLimitMinutes(null);
    assertEquals(publishedQuiz.getAvailableUntil(),attemptService.computeExpiresAt(publishedQuiz,baseTime));
    publishedQuiz.setAvailableUntil(null);
    assertNull(attemptService.computeExpiresAt(publishedQuiz,baseTime));
}
@Test void remainingSecondsWithoutExpiryAndTimerAreUnlimited() {
    publishedQuiz.setTimeLimitMinutes(null); publishedQuiz.setAvailableUntil(null);
    QuizAttempt attempt = new QuizAttempt(); attempt.setStatus(QuizAttemptStatus.IN_PROGRESS); attempt.setStartedAt(baseTime);
    assertNull(attemptService.calculateRemainingSeconds(publishedQuiz,attempt,baseTime));
}
}
