package com.olp.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;

import com.olp.dto.AssignmentCreateRequest;
import com.olp.dto.AssignmentSubmissionRequest;
import com.olp.dto.AssignmentUpdateRequest;
import com.olp.entity.Assignment;
import com.olp.entity.AssignmentSubmission;
import com.olp.entity.Course;
import com.olp.entity.User;
import com.olp.repository.AssignmentRepository;
import com.olp.repository.AssignmentSubmissionRepository;
import com.olp.repository.CourseInstructorRepository;
import com.olp.repository.CourseModuleRepository;
import com.olp.repository.CourseRepository;
import com.olp.repository.EnrollmentRepository;
import com.olp.repository.LessonRepository;
import com.olp.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AssignmentServiceBranchCoverageTest {

    @Mock private AssignmentRepository assignmentRepository;
    @Mock private AssignmentSubmissionRepository assignmentSubmissionRepository;
    @Mock private CourseRepository courseRepository;
    @Mock private CourseModuleRepository courseModuleRepository;
    @Mock private LessonRepository lessonRepository;
    @Mock private CourseInstructorRepository courseInstructorRepository;
    @Mock private EnrollmentRepository enrollmentRepository;
    @Mock private UserRepository userRepository;
    @Mock private ApplicationEventPublisher eventPublisher;

    private AssignmentService service;
    private AssignmentService noCoRepoService;
    private User instructor;
    private User student;
    private User admin;
    private Course course;
    private Assignment assignment;

    @BeforeEach
    void setUp() {
        service = new AssignmentService(
                assignmentRepository, assignmentSubmissionRepository, courseRepository,
                courseModuleRepository, lessonRepository, courseInstructorRepository,
                enrollmentRepository, userRepository, eventPublisher);
        service.setClock(Clock.fixed(Instant.parse("2026-06-01T12:00:00Z"), ZoneOffset.UTC));

        noCoRepoService = new AssignmentService(
                assignmentRepository, assignmentSubmissionRepository, courseRepository,
                courseModuleRepository, lessonRepository, null,
                enrollmentRepository, userRepository, eventPublisher);
        noCoRepoService.setClock(null);

        instructor = new User("Inst", "inst@olp.com", "pw", "instructor");
        instructor.setId(1);
        student = new User("Stu", "stu@olp.com", "pw", "student");
        student.setId(2);
        admin = new User("Adm", "adm@olp.com", "pw", "admin");
        admin.setId(3);

        course = new Course();
        course.setId(10);
        course.setTitle("Java");
        course.setInstructor(instructor);

        assignment = new Assignment();
        assignment.setId(100);
        assignment.setCourse(course);
        assignment.setCreatedBy(instructor);
        assignment.setTitle("A1");
        assignment.setInstructions("Inst");
        assignment.setDeadline(LocalDateTime.of(2026, 6, 1, 10, 0));
        assignment.setMaxMarks(BigDecimal.TEN);
        assignment.setSubmissionType("FILE");
        assignment.setLatePolicy("ALLOW");
        assignment.setLatePenaltyPercentage(BigDecimal.ZERO);
        assignment.setStatus("PUBLISHED");

        when(courseRepository.findById(10)).thenReturn(Optional.of(course));
        when(assignmentRepository.findById(100)).thenReturn(Optional.of(assignment));
        when(assignmentRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(assignmentSubmissionRepository.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void createAndUpdateAssignment_normalizationAndPenaltyBranches() {
        AssignmentCreateRequest cReq = new AssignmentCreateRequest();
        cReq.setCourseId(10);
        cReq.setTitle("HW1");
        cReq.setDeadline(LocalDateTime.now().plusDays(1));
        cReq.setSubmissionType("   "); // blank -> FILE
        cReq.setLatePolicy("   "); // blank -> REJECT
        cReq.setStatus("   "); // blank -> PUBLISHED
        cReq.setLatePenaltyPercentage(BigDecimal.valueOf(101)); // > 100
        assertThrows(IllegalArgumentException.class, () -> service.createAssignment(instructor, cReq));

        cReq.setLatePenaltyPercentage(BigDecimal.valueOf(-1));
        assertThrows(IllegalArgumentException.class, () -> service.createAssignment(instructor, cReq));

        cReq.setLatePenaltyPercentage(BigDecimal.TEN);
        assertNotNull(service.createAssignment(instructor, cReq));

        // Invalid submissionType, latePolicy, status
        cReq.setSubmissionType("VIDEO");
        assertThrows(IllegalArgumentException.class, () -> service.createAssignment(instructor, cReq));
        cReq.setSubmissionType("FILE");
        cReq.setLatePolicy("IGNORE");
        assertThrows(IllegalArgumentException.class, () -> service.createAssignment(instructor, cReq));
        cReq.setLatePolicy("ALLOW");
        cReq.setStatus("DELETED");
        assertThrows(IllegalArgumentException.class, () -> service.createAssignment(instructor, cReq));

        // Update assignment penalty > 100 & < 0 & valid status/policy
        AssignmentUpdateRequest uReq = new AssignmentUpdateRequest();
        uReq.setLatePenaltyPercentage(BigDecimal.valueOf(150));
        assertThrows(IllegalArgumentException.class, () -> service.updateAssignment(instructor, 100, uReq));
        uReq.setLatePenaltyPercentage(BigDecimal.valueOf(-5));
        assertThrows(IllegalArgumentException.class, () -> service.updateAssignment(instructor, 100, uReq));
        uReq.setLatePenaltyPercentage(BigDecimal.TEN);
        uReq.setStatus("DRAFT");
        assertNotNull(service.updateAssignment(instructor, 100, uReq));
    }

    @Test
    void getAndVerifyAssociation_adminAndNullCourseInstructorBranches() {
        // Admin getAssignment & getCourseAssignments
        assertNotNull(service.getAssignment(admin, 100));
        when(assignmentRepository.findByCourseId(10)).thenReturn(List.of(assignment));
        assertEquals(1, service.getCourseAssignments(admin, 10).size());

        // course.instructor == null & noCoRepoService -> AccessDenied
        course.setInstructor(null);
        assertThrows(AccessDeniedException.class, () -> noCoRepoService.getAssignment(instructor, 100));
    }

    @Test
    void submitGradeAndVisibility_allBranches() {
        when(enrollmentRepository.existsByStudentIdAndCourseId(2, 10)).thenReturn(true);

        // null submissionType & null latePolicy on assignment
        assignment.setSubmissionType(null);
        assignment.setLatePolicy(null);
        AssignmentSubmissionRequest sReq = new AssignmentSubmissionRequest();
        sReq.setFileUrl("http://file");
        assertThrows(RuntimeException.class, () -> service.submitAssignment(student, 100, sReq)); // REJECT late

        // TEXT required with null/blank textContent
        assignment.setSubmissionType("TEXT");
        assignment.setLatePolicy("PENALTY");
        assignment.setLatePenaltyPercentage(null);
        sReq.setTextContent(null);
        assertThrows(IllegalArgumentException.class, () -> service.submitAssignment(student, 100, sReq));
        sReq.setTextContent("   ");
        assertThrows(IllegalArgumentException.class, () -> service.submitAssignment(student, 100, sReq));

        // BOTH required with only file vs only text vs neither
        assignment.setSubmissionType("BOTH");
        sReq.setFileUrl("   ");
        sReq.setTextContent("   ");
        assertThrows(IllegalArgumentException.class, () -> service.submitAssignment(student, 100, sReq));
        sReq.setFileUrl("http://file");
        assertNotNull(service.submitAssignment(student, 100, sReq));
        sReq.setFileUrl(null);
        sReq.setTextContent("My essay");
        assertNotNull(service.submitAssignment(student, 100, sReq));

        // gradeSubmission with assignment.maxMarks == null
        assignment.setMaxMarks(null);
        AssignmentSubmission sub = new AssignmentSubmission();
        sub.setId(500);
        sub.setAssignment(assignment);
        sub.setStudent(student);
        sub.setAppliedPenaltyPercentage(BigDecimal.valueOf(150));
        when(assignmentSubmissionRepository.findById(500)).thenReturn(Optional.of(sub));
        var graded = service.gradeSubmission(instructor, 500, BigDecimal.TEN, "ok");
        // effectiveMarks clamped to ZERO because penaltyPct=150% > 100%
        assertEquals(BigDecimal.ZERO, graded.getEffectiveMarks());

        // mapToSubmissionResponseForStudent: resultsWithheld / !resultsPublished && !submissionPublished
        assignment.setResultsWithheld(false);
        assignment.setResultsPublished(false);
        sub.setIsPublished(true);
        assertNotNull(service.mapToSubmissionResponseForStudent(sub).getAwardedMarks());

        sub.setIsPublished(false);
        assertNull(service.mapToSubmissionResponseForStudent(sub).getAwardedMarks());
    }
}
