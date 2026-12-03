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
class CourseCompletionServiceBatch110Test {
    @Mock CourseRepository courseRepository;
    @Mock UserRepository userRepository;
    @Mock CourseCompletionCriteriaRepository completionCriteriaRepository;
    @Mock CertificateRepository certificateRepository;
    @Mock EnrollmentRepository enrollmentRepository;
    @Mock LessonRepository lessonRepository;
    @Mock LessonProgressRepository lessonProgressRepository;
    @Mock LectureRepository lectureRepository;
    @Mock LectureProgressRepository lectureProgressRepository;
    @Mock QuizRepository quizRepository;
    @Mock QuizAttemptRepository quizAttemptRepository;
    @Mock CourseInstructorRepository courseInstructorRepository;
    @Mock CourseAuditService courseAuditService;
    @InjectMocks CourseCompletionService service;
    private User admin() { User u = new User("Admin", "admin@example.test", "unused", "admin"); u.setId(1); return u; }

    @Test void missingCriteriaCourse() {
        assertEquals("Course not found with id: 41", assertThrows(ResourceNotFoundException.class, () -> service.getCompletionCriteria(41, admin())).getMessage());
    }
    @Test void missingCourseOnConfigure() {
        assertEquals("Course not found with id: 41", assertThrows(ResourceNotFoundException.class, () -> service.configureCompletionCriteria(admin(), 41, new CourseCompletionCriteriaRequest())).getMessage());
    }
    @Test void missingEvaluationStudent() {
        assertEquals("Student not found with id: 1", assertThrows(ResourceNotFoundException.class, () -> service.evaluate(1, 41)).getMessage());
    }
    @Test void missingCertificateStudent() {
        assertEquals("Student not found with id: 1", assertThrows(ResourceNotFoundException.class, () -> service.issueCertificate(1, 41)).getMessage());
    }
    @Test void missingEvaluationCourse() {
        when(userRepository.findById(1)).thenReturn(Optional.of(admin()));
        assertEquals("Course not found with id: 41", assertThrows(ResourceNotFoundException.class, () -> service.evaluate(1, 41)).getMessage());
    }
    @Test void missingCertificateCourse() {
        when(userRepository.findById(1)).thenReturn(Optional.of(admin()));
        assertEquals("Course not found with id: 41", assertThrows(ResourceNotFoundException.class, () -> service.issueCertificate(1, 41)).getMessage());
    }
}
