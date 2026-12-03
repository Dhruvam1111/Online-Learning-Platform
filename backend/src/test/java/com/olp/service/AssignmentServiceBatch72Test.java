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
class AssignmentServiceBatch72Test {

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
private Assignment assignment() {
    Assignment a = new Assignment(); a.setId(7); a.setCourse(course); a.setTitle("Report"); a.setDeadline(deadlineUtc); a.setStatus("PUBLISHED"); return a;
}
@Test void enrolledStudentReadsAssignment() {
    Assignment a = assignment();
    when(assignmentRepository.findById(7)).thenReturn(Optional.of(a));
    when(enrollmentRepository.existsByStudentIdAndCourseId(20,100)).thenReturn(true);
    var response = assignmentService.getAssignment(student,7);
    assertEquals(7,response.getId()); assertEquals("Report",response.getTitle()); assertEquals(100,response.getCourseId());
}
@Test void instructorReadsAssignmentWithCourseAssociation() {
    when(assignmentRepository.findById(7)).thenReturn(Optional.of(assignment()));
    when(courseRepository.findById(100)).thenReturn(Optional.of(course));
    assertEquals("Report",assignmentService.getAssignment(instructor,7).getTitle());
    verifyNoInteractions(enrollmentRepository);
}
@Test void enrolledStudentCannotSubmitNullRequest() {
    when(assignmentRepository.findById(7)).thenReturn(Optional.of(assignment()));
    when(enrollmentRepository.existsByStudentIdAndCourseId(20,100)).thenReturn(true);
    assertThrows(IllegalArgumentException.class,() -> assignmentService.submitAssignment(student,7,null));
    verifyNoInteractions(assignmentSubmissionRepository);
}
@Test void ownerCanReadEmptySubmissionList() {
    when(assignmentRepository.findById(7)).thenReturn(Optional.of(assignment()));
    when(courseRepository.findById(100)).thenReturn(Optional.of(course));
    when(assignmentSubmissionRepository.findByAssignmentId(7)).thenReturn(List.of());
    assertTrue(assignmentService.getAssignmentSubmissions(instructor,7).isEmpty());
}
@Test void invalidUpdatesAreRejected() {
    Assignment a=assignment(); when(assignmentRepository.findById(7)).thenReturn(Optional.of(a));
    when(courseRepository.findById(100)).thenReturn(Optional.of(course));
    AssignmentUpdateRequest req = new AssignmentUpdateRequest(); req.setTitle(" ");
    assertThrows(IllegalArgumentException.class,()->assignmentService.updateAssignment(instructor,7,req));
    req.setTitle(null); req.setMaxMarks(BigDecimal.valueOf(-1));
    assertThrows(IllegalArgumentException.class,()->assignmentService.updateAssignment(instructor,7,req));
    req.setMaxMarks(null); req.setLatePenaltyPercentage(BigDecimal.valueOf(101));
    assertThrows(IllegalArgumentException.class,()->assignmentService.updateAssignment(instructor,7,req));
    verify(assignmentRepository,never()).save(any());
}
}
