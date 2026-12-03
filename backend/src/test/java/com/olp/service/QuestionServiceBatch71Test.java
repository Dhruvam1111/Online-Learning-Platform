package com.olp.service;
import org.springframework.test.util.ReflectionTestUtils;

import com.olp.exception.InvalidCredentialsException;
import com.olp.exception.ResourceNotFoundException;


import com.olp.dto.ApiResponse;
import com.olp.dto.QuestionEvaluationRequest;
import com.olp.dto.QuestionEvaluationResult;
import com.olp.dto.QuestionRequest;
import com.olp.dto.QuestionResponse;
import com.olp.entity.*;
import com.olp.repository.CourseInstructorRepository;
import com.olp.repository.CourseRepository;
import com.olp.repository.QuestionRepository;
import com.olp.repository.QuizQuestionRepository;
import com.olp.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class QuestionServiceBatch71Test {

    @Mock
    private QuestionRepository questionRepository;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private CourseInstructorRepository courseInstructorRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private QuizQuestionRepository quizQuestionRepository;

    @org.mockito.Spy
    private AutoGradingService autoGradingService = new AutoGradingService();

    @InjectMocks
    private QuestionService questionService;

    private User owner;
    private User coInstructor;
    private User stranger;
    private User pendingInstructor;
    private User student;
    private User admin;
    private Course course;

    @BeforeEach
    void setUp() {
        owner = new User("Dr. Owner", "owner@olp.com", "hash", "instructor", "active");
        owner.setId(1);

        coInstructor = new User("Dr. Co", "co@olp.com", "hash", "instructor", "active");
        coInstructor.setId(2);

        stranger = new User("Dr. Stranger", "stranger@olp.com", "hash", "instructor", "active");
        stranger.setId(3);

        pendingInstructor = new User("Dr. Pending", "pending@olp.com", "hash", "instructor", "pending");
        pendingInstructor.setId(4);

        student = new User("Sam Student", "student@olp.com", "hash", "student", "active");
        student.setId(5);

        admin = new User("Admin", "admin@olp.com", "hash", "admin", "active");
        admin.setId(99);

        course = new Course(owner, "Algorithms", "Core algorithms", CourseStatus.PUBLISHED);
        course.setId(10);
    }

    private QuestionRequest trueFalseRequest() {
        QuestionRequest req = new QuestionRequest();
        req.setQuestionText("Is TCP reliable?");
        req.setQuestionType("TRUE_FALSE");
        req.setCorrectAnswer("TRUE");
        return req;
    }
@Test void optionValidationRejectsBlankAndDuplicateEntries() {
    assertThrows(IllegalArgumentException.class, () -> ReflectionTestUtils.invokeMethod(questionService, "resolveOptions", List.of("A", "  "), null));
    assertThrows(IllegalArgumentException.class, () -> ReflectionTestUtils.invokeMethod(questionService, "resolveOptions", List.of("A", " a "), null));
    assertEquals(List.of("A", "B"), ReflectionTestUtils.invokeMethod(questionService, "resolveOptions", null, "[\" A \",\"B\"]"));
}
@Test void parsesCommaSeparatedAndJsonAnswers() {
    assertEquals(List.of("A", "B"), ReflectionTestUtils.invokeMethod(questionService, "resolveAnswersList", null, "A, , B", true));
    assertEquals(List.of("A", "B"), ReflectionTestUtils.invokeMethod(questionService, "resolveAnswersList", null, "[\"A\",\" B \"]", false));
    assertEquals(List.of("A,B"), ReflectionTestUtils.invokeMethod(questionService, "resolveAnswersList", null, "A,B", false));
    assertEquals(List.of(), ReflectionTestUtils.invokeMethod(questionService, "resolveAnswersList", null, " ", false));
}
@Test void rejectsNegativeMarkingInputs() {
    QuestionRequest req = trueFalseRequest();
    req.setNegativeMarks(BigDecimal.valueOf(-1));
    assertThrows(IllegalArgumentException.class, () -> questionService.createQuestion(owner, req));
    req.setNegativeMarks(BigDecimal.ZERO); req.setNumericalTolerance(BigDecimal.valueOf(-1));
    assertThrows(IllegalArgumentException.class, () -> questionService.createQuestion(owner, req));
    verify(questionRepository, never()).save(any());
}
@Test void searchMatchesExplanationAndTags() {
    Question q = new Question(); q.setQuestionText("Other question"); q.setTopic("Other topic"); q.setTags("Networks"); q.setExplanation("Uses TCP protocol");
    assertEquals(Boolean.TRUE, ReflectionTestUtils.invokeMethod(questionService, "matchesSearch", q, "networks"));
    assertEquals(Boolean.TRUE, ReflectionTestUtils.invokeMethod(questionService, "matchesSearch", q, "tcp"));
    assertEquals(Boolean.FALSE, ReflectionTestUtils.invokeMethod(questionService, "matchesSearch", q, "unrelated"));
    assertEquals(Boolean.FALSE, ReflectionTestUtils.invokeMethod(questionService, "containsTag", null, "networks"));
    assertEquals(Boolean.TRUE, ReflectionTestUtils.invokeMethod(questionService, "containsTag", "networking, TCP", "network"));
}
@Test void instructorQuestionListUsesCourseScope() {
    when(courseRepository.findById(10)).thenReturn(Optional.of(course));
    when(questionRepository.findByCourseIdOrderByCreatedAtDesc(10)).thenReturn(List.of());
    assertTrue(questionService.getQuestions(owner, 10, "TRUE_FALSE", true).isEmpty());
    verify(questionRepository).findByCourseIdOrderByCreatedAtDesc(10);
}
}
