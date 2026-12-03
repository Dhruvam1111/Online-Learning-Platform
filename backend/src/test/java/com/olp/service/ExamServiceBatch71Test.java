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
class ExamServiceBatch71Test {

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
private void ownedExam() {
    when(examRepository.findById(1)).thenReturn(Optional.of(standardExam));
    when(courseRepository.findById(100)).thenReturn(Optional.of(course));
}
@Test void updatesExamSettings() {
    ownedExam();
    when(examRepository.save(standardExam)).thenReturn(standardExam);
    ExamUpdateRequest req = new ExamUpdateRequest();
    req.setTitle(" Updated "); req.setDescription(" New description "); req.setInstructions(" New instructions ");
    req.setStartWindow(baseNow); req.setEndWindow(baseNow.plusHours(2));
    req.setDurationMinutes(45); req.setTimeZone("UTC"); req.setMaxMarks(BigDecimal.valueOf(80));
    req.setPassingMarks(BigDecimal.valueOf(30)); req.setMaxAttempts(3); req.setMinProgressPercentage(BigDecimal.valueOf(50));
    req.setRequireEnrollment(false); req.setRequirePrerequisites(false); req.setStatus("scheduled");
    var response = examService.updateExam(instructor, 1, req);
    assertEquals("Updated", response.getTitle());
    assertEquals("New description", standardExam.getDescription());
    assertEquals("New instructions", standardExam.getInstructions());
    assertEquals(45, standardExam.getDurationMinutes());
    assertEquals(3, standardExam.getMaxAttempts());
    assertEquals(BigDecimal.valueOf(80), standardExam.getMaxMarks());
    assertFalse(standardExam.getRequireEnrollment());
    assertFalse(standardExam.getRequirePrerequisites());
    verify(examRepository).save(standardExam);
}
@Test void rejectsInvalidUpdatedDuration() {
    ownedExam(); ExamUpdateRequest req = new ExamUpdateRequest(); req.setDurationMinutes(0);
    assertThrows(IllegalArgumentException.class, () -> examService.updateExam(instructor, 1, req));
    verify(examRepository, never()).save(any());
}
@Test void rejectsNegativeUpdatedMarks() {
    ownedExam(); ExamUpdateRequest req = new ExamUpdateRequest(); req.setMaxMarks(BigDecimal.valueOf(-1));
    assertThrows(IllegalArgumentException.class, () -> examService.updateExam(instructor, 1, req));
    verify(examRepository, never()).save(any());
}
@Test void rejectsZeroUpdatedAttempts() {
    ownedExam(); ExamUpdateRequest req = new ExamUpdateRequest(); req.setMaxAttempts(0);
    assertThrows(IllegalArgumentException.class, () -> examService.updateExam(instructor, 1, req));
    verify(examRepository, never()).save(any());
}
@Test void rejectsInvalidProgress() {
    ownedExam(); ExamUpdateRequest req = new ExamUpdateRequest(); req.setMinProgressPercentage(BigDecimal.valueOf(101));
    assertThrows(IllegalArgumentException.class, () -> examService.updateExam(instructor, 1, req));
    verify(examRepository, never()).save(any());
}
@Test void listsCourseExamsForOwner() {
    when(courseRepository.findById(100)).thenReturn(Optional.of(course));
    when(examRepository.findByCourseId(100)).thenReturn(List.of(standardExam));
    var result = examService.getCourseExams(instructor, 100);
    assertEquals(1, result.size()); assertEquals(1, result.get(0).getId());
    assertEquals("Midterm Examination", result.get(0).getTitle());
}
@Test void rejectsMissingCourseForExamList() {
    when(courseRepository.findById(999)).thenReturn(Optional.empty());
    assertThrows(ResourceNotFoundException.class, () -> examService.getCourseExams(instructor, 999));
    verifyNoInteractions(examRepository);
}
}
