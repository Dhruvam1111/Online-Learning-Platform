package com.olp.service;

import com.olp.exception.InvalidCredentialsException;
import com.olp.exception.ResourceNotFoundException;


import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.event.ExamScheduledEvent;
import com.olp.exception.ExamIneligibleException;
import com.olp.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for ExamService (FR-I25, Step 38).
 * Tests server-side eligibility verification (DR-ED07), server-authoritative timer enforcement (DR-ED06),
 * notification event publishing, question linking, and attempt management.
 */
@ExtendWith(MockitoExtension.class)
class ExamServiceBatch45Test {

    @Mock
    private ExamRepository examRepository;

    @Mock
    private ExamQuestionRepository examQuestionRepository;

    @Mock
    private ExamAttemptRepository examAttemptRepository;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private CourseInstructorRepository courseInstructorRepository;

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private CoursePrerequisiteRepository coursePrerequisiteRepository;

    @Mock
    private CourseProgressService courseProgressService;

    @Mock
    private QuestionRepository questionRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private ExamService examService;

    private User instructor;
    private User student;
    private User unauthorizedInstructor;
    private Course course;
    private Exam standardExam;

    private final LocalDateTime baseNow = LocalDateTime.of(2026, 11, 20, 10, 0, 0);

    @BeforeEach
    void setUp() {
        examService = new ExamService(
                examRepository,
                examQuestionRepository,
                examAttemptRepository,
                courseRepository,
                courseInstructorRepository,
                enrollmentRepository,
                coursePrerequisiteRepository,
                courseProgressService,
                questionRepository,
                userRepository,
                eventPublisher
        );

        Clock fixedClock = Clock.fixed(baseNow.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        examService.setClock(fixedClock);

        instructor = new User("Prof. Turing", "turing@olp.com", "hash", "instructor", "active");
        instructor.setId(10);

        unauthorizedInstructor = new User("Dr. Unknown", "unknown@olp.com", "hash", "instructor", "active");
        unauthorizedInstructor.setId(99);

        student = new User("Student Bob", "bob@olp.com", "hash", "student", "active");
        student.setId(20);

        course = new Course();
        course.setId(100);
        course.setTitle("Distributed Systems");
        course.setInstructor(instructor);

        standardExam = new Exam(
                course,
                instructor,
                "Midterm Examination",
                "Covers Modules 1-4",
                "No calculators allowed",
                baseNow.minusHours(1), // started at 09:00
                baseNow.plusHours(5),  // ends at 15:00
                60,                    // 60 minutes duration
                "UTC",
                new BigDecimal("100.00"),
                new BigDecimal("40.00"),
                1,                     // 1 attempt max
                new BigDecimal("75.00"), // 75% progress required
                true,                  // require prereqs
                true,                  // require enrollment
                "SCHEDULED"
        );
        standardExam.setId(1);
    }

    @Test
    void correctionPolicyMissingExamRejected() {
        when(examRepository.findById(999)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> examService.getCorrectionPolicy(student, 999));
    }
    @Test
    void correctionPolicyStudentMustBeEnrolled() {
        when(examRepository.findById(1)).thenReturn(Optional.of(standardExam));
        when(enrollmentRepository.existsByStudentIdAndCourseId(20, 100)).thenReturn(false);
        assertThrows(AccessDeniedException.class, () -> examService.getCorrectionPolicy(student, 1));
    }
    @Test
    void correctionPolicyLockedForEnrolledStudent() {
        when(examRepository.findById(1)).thenReturn(Optional.of(standardExam));
        when(enrollmentRepository.existsByStudentIdAndCourseId(20, 100)).thenReturn(true);
        when(examAttemptRepository.countByExamId(1)).thenReturn(2L);
        var result = examService.getCorrectionPolicy(student, 1);
        assertTrue(result.getIsLocked());
        assertEquals(2L, result.getAttemptCount().longValue());
        assertEquals(standardExam.getQuestionCorrectionPolicy(), result.getPolicy());
    }
    @Test
    void correctionPolicyAllowsReadWhenEnrollmentNotRequired() {
        standardExam.setRequireEnrollment(false);
        when(examRepository.findById(1)).thenReturn(Optional.of(standardExam));
        var result = examService.getCorrectionPolicy(student, 1);
        assertFalse(result.getIsLocked());
        verifyNoInteractions(enrollmentRepository);
    }
    @Test
    void correctionPolicyUpdateRequiresAuthenticatedUser() {
        assertThrows(InvalidCredentialsException.class, () -> examService.updateCorrectionPolicy(null, 1, null));
        verifyNoInteractions(examRepository);
    }
    @Test
    void correctionPolicyInternalLookupMissingExam() {
        when(examRepository.findById(999)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> examService.getCorrectionPolicyForCorrection(999));
    }

}
