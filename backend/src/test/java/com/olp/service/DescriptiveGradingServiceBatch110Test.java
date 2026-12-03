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
class DescriptiveGradingServiceBatch110Test {
    @Mock QuizAttemptAnswerRepository quizAttemptAnswerRepository;
    @Mock QuizAttemptRepository quizAttemptRepository;
    @Mock QuizRepository quizRepository;
    @Mock CourseRepository courseRepository;
    @Mock CourseInstructorRepository courseInstructorRepository;
    @Mock UserRepository userRepository;
    @InjectMocks DescriptiveGradingService service;
    private User admin() { User u = new User("Admin", "admin@example.test", "unused", "admin"); u.setId(1); return u; }

    @Test void missingGradingAnswer() {
        assertEquals("Submission answer not found with id: 41", assertThrows(ResourceNotFoundException.class, () -> service.gradeSubmission(admin(), 41, new GradeSubmissionRequest())).getMessage());
    }
    @Test void missingPublishAnswer() {
        assertEquals("Submission answer not found with id: 41", assertThrows(ResourceNotFoundException.class, () -> service.publishAnswerResult(admin(), 41)).getMessage());
    }
    @Test void missingPublishQuiz() {
        assertEquals("Quiz not found with id: 41", assertThrows(ResourceNotFoundException.class, () -> service.publishQuizResults(admin(), 41)).getMessage());
    }
    @Test void missingPublishAttempt() {
        assertEquals("Quiz attempt not found with id: 41", assertThrows(ResourceNotFoundException.class, () -> service.publishAttemptResults(admin(), 41)).getMessage());
    }
    @Test void missingAnswerFeedback() {
        assertEquals("Submission answer not found with id: 41", assertThrows(ResourceNotFoundException.class, () -> service.addOrUpdateAnswerFeedback(admin(), 41, new AnswerFeedbackRequest("feedback"))).getMessage());
    }
    @Test void missingSubmissionFeedbackUpdate() {
        assertEquals("Quiz attempt not found with id: 41", assertThrows(ResourceNotFoundException.class, () -> service.addOrUpdateSubmissionFeedback(admin(), 41, new SubmissionFeedbackRequest("feedback"))).getMessage());
    }
    @Test void missingSubmissionFeedbackRead() {
        assertEquals("Quiz attempt not found with id: 41", assertThrows(ResourceNotFoundException.class, () -> service.getSubmissionFeedback(admin(), 41)).getMessage());
    }
    @Test void missingQueueCourse() {
        assertEquals("Course not found with id: 41", assertThrows(ResourceNotFoundException.class, () -> service.getGradingQueue(admin(), 41, null, null)).getMessage());
    }
    @Test void missingQueueQuiz() {
        Course c = mock(Course.class); when(courseRepository.findById(41)).thenReturn(Optional.of(c));
        assertEquals("Quiz not found with id: 42", assertThrows(ResourceNotFoundException.class, () -> service.getGradingQueue(admin(), 41, 42, null)).getMessage());
    }
}
