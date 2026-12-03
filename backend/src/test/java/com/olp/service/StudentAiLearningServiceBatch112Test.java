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
class StudentAiLearningServiceBatch112Test {
    @Mock CourseRepository courseRepository;
    @Mock EnrollmentRepository enrollmentRepository;
    @Mock LectureRepository lectureRepository;
    @Mock LectureMaterialRepository lectureMaterialRepository;
    @Mock QuestionRepository questionRepository;
    @Mock QuizAttemptAnswerRepository quizAttemptAnswerRepository;
    @Mock ExamAttemptRepository examAttemptRepository;
    @Mock AiLearningQueryRepository aiLearningQueryRepository;
    StudentAiLearningService service;
    @BeforeEach void setup() { service = new StudentAiLearningService(courseRepository, enrollmentRepository, lectureRepository, lectureMaterialRepository, questionRepository, quizAttemptAnswerRepository, examAttemptRepository, aiLearningQueryRepository); }
    private User admin() { User u = new User("Admin", "admin@example.test", "unused", "admin"); u.setId(1); return u; }

    @Test void missingAssistantCourse() {
        assertEquals("Course not found: 41", assertThrows(ResourceNotFoundException.class, () -> service.askAssistant(admin(), new AiAskRequest(41,"Explain recursion",null,null))).getMessage());
    }
    @Test void missingSummaryCourse() {
        assertEquals("Course not found: 41", assertThrows(ResourceNotFoundException.class, () -> service.generateSummary(admin(), new AiSummaryRequest(41,null,null))).getMessage());
    }
    @Test void missingWeakTopicsCourse() {
        assertEquals("Course not found: 41", assertThrows(ResourceNotFoundException.class, () -> service.identifyWeakTopics(admin(),41)).getMessage());
    }
    @Test void missingRecommendationCourse() {
        assertEquals("Course not found: 41", assertThrows(ResourceNotFoundException.class, () -> service.recommendLearningResources(admin(),41)).getMessage());
    }
    @Test void missingPdfCourse() {
        assertEquals("Course not found: 41", assertThrows(ResourceNotFoundException.class, () -> service.askAssistantWithPdf(admin(),41,"Explain recursion",null,null,null)).getMessage());
    }
    @Test void missingSummaryLecture() {
        Course c = mock(Course.class); when(c.getId()).thenReturn(41); when(courseRepository.findById(41)).thenReturn(Optional.of(c));
        assertEquals("Lecture not found: 42", assertThrows(ResourceNotFoundException.class, () -> service.generateSummary(admin(),new AiSummaryRequest(41,42,null))).getMessage());
    }
    @Test void missingSummaryMaterial() {
        Course c = mock(Course.class); when(c.getId()).thenReturn(41); when(courseRepository.findById(41)).thenReturn(Optional.of(c));
        assertEquals("Material not found: 42", assertThrows(ResourceNotFoundException.class, () -> service.generateSummary(admin(),new AiSummaryRequest(41,null,42))).getMessage());
    }
}
