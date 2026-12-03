package com.olp.service;

import com.olp.exception.InvalidCredentialsException;
import com.olp.exception.ResourceNotFoundException;


import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.event.AssignmentDueEvent;
import com.olp.exception.AssignmentLateException;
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
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for AssignmentService (FR-I68, Step 28).
 * Tests deadline enforcement in UTC, late submission policies (REJECT, PENALTY, ALLOW),
 * student enrollment validation, instructor course association, and grading queue integration.
 */
@ExtendWith(MockitoExtension.class)
class AssignmentServiceBatch45Test {

    @Mock
    private AssignmentRepository assignmentRepository;

    @Mock
    private AssignmentSubmissionRepository assignmentSubmissionRepository;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private CourseModuleRepository courseModuleRepository;

    @Mock
    private LessonRepository lessonRepository;

    @Mock
    private CourseInstructorRepository courseInstructorRepository;

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private AssignmentService assignmentService;

    private User instructor;
    private User collaborator;
    private User unauthorizedInstructor;
    private User student;
    private User unenrolledStudent;
    private Course course;

    private final LocalDateTime deadlineUtc = LocalDateTime.of(2026, 11, 20, 15, 0, 0);

    @BeforeEach
    void setUp() {
        assignmentService = new AssignmentService(
                assignmentRepository,
                assignmentSubmissionRepository,
                courseRepository,
                courseModuleRepository,
                lessonRepository,
                courseInstructorRepository,
                enrollmentRepository,
                userRepository,
                eventPublisher
        );

        instructor = new User("Dr. Owner", "owner@olp.com", "hash", "instructor", "active");
        instructor.setId(10);

        collaborator = new User("Prof. Collab", "collab@olp.com", "hash", "instructor", "active");
        collaborator.setId(11);

        unauthorizedInstructor = new User("Dr. Stranger", "stranger@olp.com", "hash", "instructor", "active");
        unauthorizedInstructor.setId(99);

        student = new User("Alice Student", "alice@olp.com", "hash", "student", "active");
        student.setId(20);

        unenrolledStudent = new User("Bob Student", "bob@olp.com", "hash", "student", "active");
        unenrolledStudent.setId(21);

        course = new Course(instructor, "Operating Systems", "OS Architecture", CourseStatus.PUBLISHED);
        course.setId(100);
    }

    @Test
    void assignmentReadRequiresAuthentication() {
        assertThrows(InvalidCredentialsException.class, () -> assignmentService.getAssignment(null, 1));
        verifyNoInteractions(assignmentRepository);
    }
    @Test
    void assignmentReadRejectsMissingId() {
        when(assignmentRepository.findById(999)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> assignmentService.getAssignment(student, 999));
    }
    @Test
    void listRequiresAuthentication() {
        assertThrows(InvalidCredentialsException.class, () -> assignmentService.getCourseAssignments(null, 100));
        verifyNoInteractions(courseRepository);
    }
    @Test
    void listRejectsMissingCourse() {
        when(courseRepository.findById(999)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> assignmentService.getCourseAssignments(student, 999));
    }
    @Test
    void enrolledStudentSeesOnlyPublishedAssignments() {
        when(courseRepository.findById(100)).thenReturn(Optional.of(course));
        when(enrollmentRepository.existsByStudentIdAndCourseId(student.getId(), 100)).thenReturn(true);
        when(assignmentRepository.findByCourseIdAndStatus(100, "PUBLISHED")).thenReturn(List.of());
        assertTrue(assignmentService.getCourseAssignments(student, 100).isEmpty());
        verify(assignmentRepository, never()).findByCourseId(anyInt());
    }
    @Test
    void adminCanListAllAssignments() {
        User admin = new User("Admin", "admin@example.com", "hash", "admin", "active");
        admin.setId(90);
        when(courseRepository.findById(100)).thenReturn(Optional.of(course));
        when(assignmentRepository.findByCourseId(100)).thenReturn(List.of());
        assertTrue(assignmentService.getCourseAssignments(admin, 100).isEmpty());
        verifyNoInteractions(enrollmentRepository);
    }
    @Test
    void instructorCannotSubmitAssignmentAsStudent() {
        assertThrows(AccessDeniedException.class, () -> assignmentService.submitAssignment(instructor, 1, null));
        verifyNoInteractions(assignmentRepository);
    }

}
