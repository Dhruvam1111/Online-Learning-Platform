package com.olp.service;

import com.olp.exception.InvalidCredentialsException;
import com.olp.exception.ResourceNotFoundException;


import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class QuizServiceBatch45Test {

    @Mock
    private QuizRepository quizRepository;

    @Mock
    private QuestionRepository questionRepository;

    @Mock
    private QuizQuestionRepository quizQuestionRepository;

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

    @InjectMocks
    private QuizService quizService;

    private User owner;
    private User coInstructor;
    private User stranger;
    private User pendingInstructor;
    private User student;
    private Course course;
    private Course otherCourse;
    private CourseModule module;
    private CourseModule otherModule;
    private CourseSection section;
    private Lesson quizLesson;
    private Lesson videoLesson;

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

        course = new Course(owner, "Java Backend Engineering", "Deep dive", CourseStatus.DRAFT);
        course.setId(10);

        otherCourse = new Course(stranger, "Cooking 101", "Recipes", CourseStatus.PUBLISHED);
        otherCourse.setId(20);

        module = new CourseModule(course, "Module 1", "Basics", 1);
        module.setId(100);

        otherModule = new CourseModule(otherCourse, "Other Module", "Other", 1);
        otherModule.setId(200);

        section = new CourseSection(module, "Section 1.1", "Intro", 1);
        section.setId(1000);

        quizLesson = new Lesson(section, "Module 1 Checkpoint Quiz", LessonType.QUIZ, 1);
        quizLesson.setId(500);

        videoLesson = new Lesson(section, "Intro Video", LessonType.VIDEO, 2);
        videoLesson.setId(501);
    }

    @Test
    void nullModuleRejectedBeforeLookup() {
        assertThrows(IllegalArgumentException.class, () -> quizService.getQuizzesByModule(owner, 10, null));
        verifyNoInteractions(courseModuleRepository);
    }
    @Test
    void missingModuleRejected() {
        when(courseModuleRepository.findById(888)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> quizService.getQuizzesByModule(owner, 10, 888));
    }
    @Test
    void listModuleWithoutExplicitCourseUsesModuleCourse() {
        when(courseModuleRepository.findById(100)).thenReturn(Optional.of(module));
        when(courseRepository.findById(10)).thenReturn(Optional.of(course));
        when(quizRepository.findByModuleIdOrderByCreatedAtDesc(100)).thenReturn(List.of());
        assertTrue(quizService.getQuizzesByModule(owner, null, 100).isEmpty());
    }
    @Test
    void totalMarksSkipsQuestionWithoutAnyMarks() {
        QuizQuestion link = mock(QuizQuestion.class);
        Question question = mock(Question.class);
        when(link.getQuestion()).thenReturn(question);
        assertEquals(BigDecimal.ZERO, quizService.calculateTotalMarks(List.of(link)));
    }
    @Test
    void blankStatusUsesUnfilteredListing() {
        when(quizRepository.findByAssociatedInstructorId(1)).thenReturn(List.of());
        assertTrue(quizService.getMyQuizzes(owner, "   ").isEmpty());
    }
    @Test
    void excessiveTitleIsRejected() {
        when(courseRepository.findById(10)).thenReturn(Optional.of(course));
        QuizRequest req = new QuizRequest();
        req.setCourseId(10);
        req.setTitle("x".repeat(201));
        assertTrue(assertThrows(IllegalArgumentException.class, () -> quizService.createQuiz(owner, req)).getMessage().contains("200"));
        verifyNoInteractions(quizRepository);
    }

}
