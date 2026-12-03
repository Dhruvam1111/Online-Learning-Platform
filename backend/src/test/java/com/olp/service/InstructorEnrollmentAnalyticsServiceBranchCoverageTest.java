package com.olp.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.TestingAuthenticationToken;

import com.olp.dto.CourseRosterResponse;
import com.olp.dto.EnrolledStudentResponse;
import com.olp.entity.Course;
import com.olp.entity.CourseInstructor;
import com.olp.entity.CourseStatus;
import com.olp.entity.User;
import com.olp.exception.InvalidCredentialsException;
import com.olp.repository.CourseInstructorRepository;
import com.olp.repository.CourseRepository;
import com.olp.repository.EnrollmentRepository;
import com.olp.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class InstructorEnrollmentAnalyticsServiceBranchCoverageTest {

    @Mock private EnrollmentRepository enrollmentRepository;
    @Mock private CourseRepository courseRepository;
    @Mock private CourseInstructorRepository courseInstructorRepository;
    @Mock private InstructorRosterService rosterService;
    @Mock private UserRepository userRepository;

    private InstructorEnrollmentAnalyticsService service;
    private User instructor;
    private User roleAdmin;
    private Course c1;
    private Course c2;

    @BeforeEach
    void setUp() {
        service = new InstructorEnrollmentAnalyticsService(
                enrollmentRepository, courseRepository, courseInstructorRepository, rosterService, userRepository);
        instructor = new User("Inst", "inst@olp.com", "pw", "instructor");
        instructor.setId(1);
        roleAdmin = new User("Adm", "adm@olp.com", "pw", "ROLE_ADMIN");
        roleAdmin.setId(2);

        c1 = new Course();
        c1.setId(10);
        c1.setTitle("Java");
        c1.setStatus((CourseStatus) null); // covers c.getStatus() != null ? ... : "DRAFT"
        c1.setInstructor(instructor);

        c2 = new Course();
        c2.setId(20);
        c2.setTitle("Python");
        c2.setStatus(CourseStatus.PUBLISHED);
        c2.setInstructor(null);

        when(courseRepository.findById(10)).thenReturn(Optional.of(c1));
        when(courseRepository.findById(20)).thenReturn(Optional.of(c2));
    }

    @Test
    void resolveUserAndAccessBranches() {
        assertThrows(InvalidCredentialsException.class, () -> service.resolveUser(null));
        assertThrows(InvalidCredentialsException.class, () -> service.resolveUser(new TestingAuthenticationToken(null, null)));

        // ROLE_ADMIN branch in verifyCourseAccess (course.instructor == null, not co-instructor)
        when(courseInstructorRepository.existsByCourseIdAndInstructorId(20, 2)).thenReturn(false);
        when(rosterService.getCourseRoster(eq(20), any(), anyInt(), anyInt(), any(), any(), eq(roleAdmin)))
                .thenReturn(new CourseRosterResponse(20, "Python", null, Collections.emptyList(), 0, 20, 0, 0, true));
        assertNotNull(service.getCourseEnrollmentAnalytics(20, null, 0, null, null, 0, roleAdmin));

        // Non-owner, non-coInstructor, non-admin
        User outsider = new User("Out", "out@olp.com", "pw", "student");
        outsider.setId(99);
        assertThrows(AccessDeniedException.class,
                () -> service.getCourseEnrollmentAnalytics(20, "DAILY", 7, null, null, 7, outsider));
    }

    @Test
    void courseAnalytics_growthRetentionAndIntervals() {
        LocalDateTime now = LocalDateTime.now();
        // previousMonthCount > 0 -> growthRate calculated
        when(enrollmentRepository.countByCourseId(10)).thenReturn(5L);
        when(enrollmentRepository.countByCourseIdAndEnrolledAtGreaterThanEqual(eq(10), any())).thenReturn(4L);
        when(enrollmentRepository.countByCourseIdAndEnrolledAtBetween(eq(10), any(), any())).thenReturn(2L);

        EnrolledStudentResponse completedCert = new EnrolledStudentResponse();
        completedCert.setProgressPercentage(null);
        completedCert.setCertificateIssued(true);

        EnrolledStudentResponse inProgressActive = new EnrolledStudentResponse();
        inProgressActive.setProgressPercentage(50.0);
        inProgressActive.setLastActivityAt(now.minusDays(1));
        inProgressActive.setEnrolledAt(now.minusDays(2));

        EnrolledStudentResponse notStartedDropped = new EnrolledStudentResponse();
        notStartedDropped.setProgressPercentage(0.0);
        notStartedDropped.setLastActivityAt(null);
        notStartedDropped.setEnrolledAt(now.minusDays(20)); // older than 14 days

        EnrolledStudentResponse notStartedRecent = new EnrolledStudentResponse();
        notStartedRecent.setProgressPercentage(0.0);
        notStartedRecent.setLastActivityAt(now.minusDays(40));
        notStartedRecent.setEnrolledAt(now.minusDays(2));

        when(rosterService.getCourseRoster(eq(10), any(), anyInt(), anyInt(), any(), any(), eq(instructor)))
                .thenReturn(new CourseRosterResponse(10, "Java", null,
                        List.of(completedCert, inProgressActive, notStartedDropped, notStartedRecent), 0, 20, 4, 1, true));

        var resp = service.getCourseEnrollmentAnalytics(
                10, "   ", null, now.minusDays(10), now, null, instructor);
        assertEquals("DAILY", resp.getInterval());
        assertNotNull(resp.getSummary());

        // previousMonthCount == 0, currentMonthCount > 0 -> 100.0
        when(enrollmentRepository.countByCourseIdAndEnrolledAtBetween(eq(10), any(), any())).thenReturn(0L);
        var resp2 = service.getCourseEnrollmentAnalytics(
                10, "weekly", 14, null, null, 10, instructor);
        assertEquals("WEEKLY", resp2.getInterval());
        assertNotNull(resp2.getSummary());
    }

    @Test
    void overview_adminCoInstructorAndDuplicateCourseBranches() {
        when(courseRepository.findByInstructorId(1)).thenReturn(List.of(c1));
        CourseInstructor ciDup = new CourseInstructor(c1, instructor, "CO_INSTRUCTOR");
        CourseInstructor ciNull = new CourseInstructor();
        CourseInstructor ciNew = new CourseInstructor(c2, instructor, "CO_INSTRUCTOR");
        when(courseInstructorRepository.findByInstructorId(1)).thenReturn(List.of(ciDup, ciNull, ciNew));
        when(rosterService.getCourseRoster(anyInt(), any(), anyInt(), anyInt(), any(), any(), eq(instructor)))
                .thenReturn(new CourseRosterResponse(10, "C", null, Collections.emptyList(), 0, 20, 0, 0, true));

        var overview = service.getInstructorOverview(null, -5, LocalDateTime.now().minusDays(5), LocalDateTime.now(), instructor);
        assertEquals(2, overview.getTotalCourses());

        // ROLE_ADMIN overview
        when(courseRepository.findAll()).thenReturn(List.of(c1));
        when(rosterService.getCourseRoster(anyInt(), any(), anyInt(), anyInt(), any(), any(), eq(roleAdmin)))
                .thenReturn(new CourseRosterResponse(10, "C", null, Collections.emptyList(), 0, 20, 0, 0, true));
        assertEquals(1, service.getInstructorOverview("MONTHLY", 30, null, null, roleAdmin).getTotalCourses());
    }
}
