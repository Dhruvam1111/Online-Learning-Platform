package com.olp.service;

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
class QuestionServiceBatch46Test {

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
    @Test
    void trueFalseRejectsThreeOptions() {
        QuestionRequest req = trueFalseRequest();
        req.setOptions(List.of("TRUE", "FALSE", "MAYBE"));
        assertThrows(IllegalArgumentException.class, () -> questionService.createQuestion(owner, req));
    }
    @Test
    void trueFalseRejectsInvalidOption() {
        QuestionRequest req = trueFalseRequest();
        req.setOptions(List.of("TRUE", "MAYBE"));
        assertThrows(IllegalArgumentException.class, () -> questionService.createQuestion(owner, req));
    }
    @Test
    void trueFalseRejectsMultipleAnswers() {
        QuestionRequest req = trueFalseRequest();
        req.setCorrectAnswers(List.of("TRUE", "FALSE"));
        assertThrows(IllegalArgumentException.class, () -> questionService.createQuestion(owner, req));
    }
    @Test
    void malformedOptionsJsonRejected() {
        QuestionRequest req = trueFalseRequest();
        req.setOptionsJson("not-json");
        assertTrue(assertThrows(IllegalArgumentException.class, () -> questionService.createQuestion(owner, req)).getMessage().contains("Invalid JSON"));
    }
    @Test
    void negativeNumericalToleranceRejected() {
        QuestionRequest req = trueFalseRequest();
        req.setNumericalTolerance(BigDecimal.valueOf(-1));
        assertTrue(assertThrows(IllegalArgumentException.class, () -> questionService.createQuestion(owner, req)).getMessage().contains("tolerance"));
    }
    @Test
    void missingNumericAnswerRejected() {
        QuestionRequest req = trueFalseRequest();
        req.setQuestionType("NUMERICAL");
        req.setCorrectAnswer("   ");
        assertThrows(IllegalArgumentException.class, () -> questionService.createQuestion(owner, req));
    }

}
