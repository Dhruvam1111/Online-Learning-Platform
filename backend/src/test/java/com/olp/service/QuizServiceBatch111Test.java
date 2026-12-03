package com.olp.service;

import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import java.util.*;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class QuizServiceBatch111Test {
    @Mock QuizRepository quizRepository;
    @Mock QuestionRepository questionRepository;
    @Mock QuizQuestionRepository quizQuestionRepository;
    @Mock CourseRepository courseRepository;
    @Mock CourseModuleRepository courseModuleRepository;
    @Mock LessonRepository lessonRepository;
    @Mock CourseInstructorRepository courseInstructorRepository;
    @Mock UserRepository userRepository;
    @InjectMocks QuizService service;
    private User admin() { User u = new User("Admin", "admin@example.test", "unused", "admin"); u.setId(1); return u; }
    private void prepareQuiz() {
        Course c = mock(Course.class); when(c.getId()).thenReturn(42);
        Quiz q = mock(Quiz.class); when(q.getId()).thenReturn(41); when(q.getCourse()).thenReturn(c);
        when(quizRepository.findByIdWithDetails(41)).thenReturn(Optional.of(q));
        when(courseRepository.findById(42)).thenReturn(Optional.of(c));
    }
    @Test void missingQuizRead() {
        assertEquals("Quiz not found with id: 41", assertThrows(ResourceNotFoundException.class, () -> service.getQuizById(admin(), 41)).getMessage());
    }
    @Test void missingQuestionListQuiz() {
        assertEquals("Quiz not found with id: 41", assertThrows(ResourceNotFoundException.class, () -> service.getQuizQuestions(admin(), 41)).getMessage());
    }
    @Test void missingAssociatedCourse() {
        assertEquals("Course not found with id: 41", assertThrows(ResourceNotFoundException.class, () -> service.verifyCourseAssociation(41, admin())).getMessage());
    }
    @Test void resolvedPrincipal() {
        Authentication auth = mock(Authentication.class); User u = admin(); when(auth.getPrincipal()).thenReturn(u); assertSame(u, service.resolveUser(auth));
    }
    @Test void missingMappingOnUpdate() {
        prepareQuiz();
        assertEquals("Quiz question mapping not found with id: 43 in quiz: 41", assertThrows(ResourceNotFoundException.class, () -> service.updateQuizQuestion(admin(), 41, 43, new QuizQuestionRequest())).getMessage());
    }
    @Test void missingMappingOnRemove() {
        prepareQuiz();
        assertEquals("Quiz question mapping not found with id: 43 in quiz: 41", assertThrows(ResourceNotFoundException.class, () -> service.removeQuestionFromQuiz(admin(), 41, 43)).getMessage());
    }
}
