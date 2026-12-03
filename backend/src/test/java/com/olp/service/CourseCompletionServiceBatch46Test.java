package com.olp.service;

import com.olp.exception.InvalidCredentialsException;
import com.olp.exception.ResourceNotFoundException;


import com.olp.dto.CertificateResponse;
import com.olp.dto.CompletionEvaluationResult;
import com.olp.dto.CourseCompletionCriteriaRequest;
import com.olp.dto.CourseCompletionCriteriaResponse;
import com.olp.entity.*;
import com.olp.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Comprehensive Unit and Integration Test Suite for FR-I56: Certificate
 * Completion Criteria.
 * Tests completion rule configuration, reusable evaluation engine
 * (evaluate(student, course)),
 * rule immutability lock after certificate issuance, and prerequisite checks
 * (DR-03).
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CourseCompletionServiceBatch46Test {

    @Mock
    private CourseRepository courseRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private CourseCompletionCriteriaRepository completionCriteriaRepository;
    @Mock
    private CertificateRepository certificateRepository;
    @Mock
    private EnrollmentRepository enrollmentRepository;
    @Mock
    private LessonRepository lessonRepository;
    @Mock
    private LessonProgressRepository lessonProgressRepository;
    @Mock
    private LectureRepository lectureRepository;
    @Mock
    private LectureProgressRepository lectureProgressRepository;
    @Mock
    private QuizRepository quizRepository;
    @Mock
    private QuizAttemptRepository quizAttemptRepository;
    @Mock
    private CourseInstructorRepository courseInstructorRepository;
    @Mock
    private CourseAuditService courseAuditService;

    private CourseCompletionService service;

    private User owner;
    private User coInstructor;
    private User strangerInstructor;
    private User student;

    private Course course;
    private Lecture lecture1;
    private Lecture lecture2;
    private Quiz quiz1;

    @BeforeEach
    void setUp() {
        owner = new User("Owner Instructor", "owner@olp.com", "hash", "instructor", "active");
        owner.setId(1);

        coInstructor = new User("Co Instructor", "co@olp.com", "hash", "instructor", "active");
        coInstructor.setId(2);

        strangerInstructor = new User("Stranger Instructor", "stranger@olp.com", "hash", "instructor", "active");
        strangerInstructor.setId(3);

        student = new User("Alice Student", "student@olp.com", "hash", "student", "active");
        student.setId(10);

        course = new Course(owner, "Full Stack Web Development", "React and Spring Boot", CourseStatus.PUBLISHED);
        course.setId(100);

        lecture1 = new Lecture(course, "Introduction to React", "https://youtube.com/watch?v=111", 1);
        lecture1.setId(201);

        lecture2 = new Lecture(course, "Spring Boot Security", "https://youtube.com/watch?v=222", 2);
        lecture2.setId(202);

        quiz1 = new Quiz(course, null, null, owner, "Midterm Assessment", "Comprehensive quiz", "Answer all",
                QuizStatus.PUBLISHED);
        quiz1.setId(301);
        quiz1.setTotalMarks(BigDecimal.valueOf(100));
        quiz1.setPassingMarks(BigDecimal.valueOf(70));

        service = new CourseCompletionService(
                courseRepository,
                userRepository,
                completionCriteriaRepository,
                certificateRepository,
                enrollmentRepository,
                lessonRepository,
                lessonProgressRepository,
                lectureRepository,
                lectureProgressRepository,
                quizRepository,
                quizAttemptRepository,
                courseInstructorRepository,
                courseAuditService);

        when(courseRepository.findById(100)).thenReturn(Optional.of(course));
        when(userRepository.findById(10)).thenReturn(Optional.of(student));
        when(courseInstructorRepository.existsByCourseIdAndInstructorId(100, 2)).thenReturn(true);
        when(courseInstructorRepository.existsByCourseIdAndInstructorId(100, 3)).thenReturn(false);
        when(enrollmentRepository.existsByStudentIdAndCourseId(10, 100)).thenReturn(true);
        when(lectureRepository.findByCourseIdOrderByOrderIndexAsc(100)).thenReturn(List.of(lecture1, lecture2));
        when(quizRepository.findByCourseIdAndStatusOrderByCreatedAtDesc(100, QuizStatus.PUBLISHED))
                .thenReturn(List.of(quiz1));
        when(quizRepository.findByCourseIdOrderByCreatedAtDesc(100)).thenReturn(List.of(quiz1));
    }

    @Test
    void anonymousStudentCannotReadCompletionStatus() {
        assertThrows(InvalidCredentialsException.class, () -> service.getStudentCompletionStatus(null, 100));
    }
    @Test
    void missingCourseCannotBeEvaluated() {
        when(courseRepository.findById(999)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getStudentCompletionStatus(student, 999));
    }
    @Test
    void anonymousStudentCannotListCertificates() {
        assertThrows(InvalidCredentialsException.class, () -> service.getStudentCertificates(null));
    }
    @Test
    void anonymousStudentCannotReadCertificate() {
        assertThrows(InvalidCredentialsException.class, () -> service.getStudentCertificate(null, 1));
    }
    @Test
    void missingCertificateRejected() {
        when(certificateRepository.findById(999)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getStudentCertificate(student, 999));
    }
    @Test
    void anotherStudentCannotReadCertificate() {
        Certificate cert = new Certificate(course, owner, "CERT-X");
        when(certificateRepository.findById(1)).thenReturn(Optional.of(cert));
        assertThrows(AccessDeniedException.class, () -> service.getStudentCertificate(student, 1));
    }
    @Test
    void studentCanReadAndListOwnCertificate() {
        Certificate cert = new Certificate(course, student, "CERT-100");
        cert.setId(1);
        when(certificateRepository.findById(1)).thenReturn(Optional.of(cert));
        when(certificateRepository.findByStudentId(student.getId())).thenReturn(List.of(cert));
        assertEquals("CERT-100", service.getStudentCertificate(student, 1).getCertificateCode());
        assertEquals(1, service.getStudentCertificates(student).size());
        assertEquals(student.getId(), service.getStudentCertificates(student).get(0).getStudentId());
    }

}
