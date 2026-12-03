package com.olp.service;

import com.olp.dto.CourseDraftRequest;
import com.olp.dto.CourseInstructorResponse;
import com.olp.dto.CoursePrerequisiteRequest;
import com.olp.dto.CourseResponse;
import com.olp.dto.CreateCourseRequest;
import com.olp.dto.PageResponse;
import com.olp.dto.UpdateCourseRequest;
import com.olp.dto.UpdateCourseStatusRequest;
import com.olp.entity.Course;
import com.olp.entity.CourseInstructor;
import com.olp.entity.CourseInstructorRole;
import com.olp.entity.CoursePrerequisite;
import com.olp.entity.CourseStatus;
import com.olp.entity.InstructorProfile;
import com.olp.entity.User;
import com.olp.exception.InvalidCredentialsException;
import com.olp.exception.ResourceNotFoundException;
import com.olp.repository.CertificateRepository;
import com.olp.repository.CourseInstructorRepository;
import com.olp.repository.CoursePrerequisiteRepository;
import com.olp.repository.CourseRepository;
import com.olp.repository.EnrollmentRepository;
import com.olp.repository.InstructorProfileRepository;
import com.olp.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InstructorCourseServiceBatch47Test {

    @Mock
    private CourseRepository courseRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private CourseInstructorRepository courseInstructorRepository;
    @Mock
    private CoursePrerequisiteRepository coursePrerequisiteRepository;
    @Mock
    private InstructorProfileRepository instructorProfileRepository;
    @Mock
    private EnrollmentRepository enrollmentRepository;
    @Mock
    private CoursePricingService coursePricingService;
    @Mock
    private CoursePreviewService coursePreviewService;
    @Mock
    private CourseSubmissionService courseSubmissionService;
    @Mock
    private CertificateRepository certificateRepository;

    @InjectMocks
    private InstructorCourseService service;

    private User instructor(Integer id) {
        User user = new User("Dr. Chen", "chen" + id + "@olp.com", "hash", "instructor");
        user.setId(id);
        return user;
    }

    private User student(Integer id) {
        User user = new User("Sam Student", "sam" + id + "@olp.com", "hash", "student");
        user.setId(id);
        return user;
    }

    private Course course(Integer id, User owner) {
        Course course = new Course(owner, "Original Title", "Original Description", CourseStatus.DRAFT);
        course.setId(id);
        return course;
    }

    private Course givenOwnedCourse(Integer courseId, User owner) {
        Course course = course(courseId, owner);
        when(courseRepository.findById(courseId)).thenReturn(Optional.of(course));
        return course;
    }

    private void stubSaveReturnsArgument() {
        when(courseRepository.save(any(Course.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    // ===== resolveUser =====


    @Test void paginationRejectsInvalidBounds() {
        User user = instructor(1);
        assertThrows(IllegalArgumentException.class, () -> service.getMyCourses(user, null, -1, 10));
        assertThrows(IllegalArgumentException.class, () -> service.getMyCourses(user, null, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> service.getMyCourses(user, null, 0, 101));
        verifyNoInteractions(courseRepository);
    }
    @Test void nullPageFallsBackToEmptyPage() {
        User user = instructor(1);
        assertNotNull(service.getMyCourses(user, " ", " ", 0, 10));
        verify(courseRepository).findAssociatedCoursesByInstructor(eq(1), any(Pageable.class));
    }
    @Test void searchAndStatusUseCombinedQuery() {
        User user = instructor(1);
        when(courseRepository.searchAssociatedCoursesByInstructorAndStatus(eq(1), eq(CourseStatus.DRAFT), eq("java"), any(Pageable.class))).thenReturn(Page.empty());
        assertNotNull(service.getMyCourses(user, "DRAFT", " java ", 0, 10));
        verify(courseRepository).searchAssociatedCoursesByInstructorAndStatus(eq(1), eq(CourseStatus.DRAFT), eq("java"), any(Pageable.class));
    }
    @Test void cannotRemovePrimaryInstructor() {
        User user = instructor(1);
        givenOwnedCourse(10, user);
        assertThrows(IllegalStateException.class, () -> service.removeCourseInstructor(user, 10, 1));
        verify(courseInstructorRepository, never()).delete(any(CourseInstructor.class));
    }
    @Test void removalRequiresTargetId() {
        User user = instructor(1);
        givenOwnedCourse(10, user);
        assertThrows(IllegalArgumentException.class, () -> service.removeCourseInstructor(user, 10, null));
    }
    @Test void draftCannotBeUnpublished() {
        User user = instructor(1);
        givenOwnedCourse(10, user);
        assertThrows(IllegalStateException.class, () -> service.unpublishCourse(user, 10));
        verify(courseRepository, never()).save(any(Course.class));
    }
    @Test void adminCourseInstructorLookupRequiresId() {
        User admin = new User("Admin", "admin@olp.com", "hash", "admin", "active");
        assertThrows(IllegalArgumentException.class, () -> service.getCourseInstructors(admin, null));
    }

}
