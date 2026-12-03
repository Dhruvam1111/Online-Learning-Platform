package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import com.olp.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.mock.web.MockMultipartFile;
import org.mockito.ArgumentCaptor;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class InstructorCourseServiceBatch116Test {

    final CourseRepository courses=mock(CourseRepository.class);
    final UserRepository users=mock(UserRepository.class);
    final CourseInstructorRepository instructors=mock(CourseInstructorRepository.class);
    final CoursePrerequisiteRepository prerequisites=mock(CoursePrerequisiteRepository.class);
    final InstructorProfileRepository profiles=mock(InstructorProfileRepository.class);
    final EnrollmentRepository enrollments=mock(EnrollmentRepository.class);
    final CoursePricingService pricing=mock(CoursePricingService.class);
    final CoursePreviewService preview=mock(CoursePreviewService.class);
    final CourseSubmissionService submissions=mock(CourseSubmissionService.class);
    User actor(String role){User user=new User();user.setId(1);user.setRole(role);user.setAccountStatus("active");return user;}
    void assertMissing(InstructorCourseService service){assertEquals("Course not found with id: 42",assertThrows(ResourceNotFoundException.class,()->service.getCourseInstructors(actor("admin"),42)).getMessage());}
    @Test void fiveArgumentConstructorSupportsAdminLookup(){assertMissing(new InstructorCourseService(courses,users,instructors,prerequisites,profiles));verify(courses).findById(42);}
    @Test void sevenArgumentConstructorSupportsAdminLookup(){assertMissing(new InstructorCourseService(courses,users,instructors,prerequisites,profiles,enrollments,pricing));verify(courses).findById(42);}
    @Test void eightArgumentConstructorSupportsAdminLookup(){assertMissing(new InstructorCourseService(courses,users,instructors,prerequisites,profiles,enrollments,pricing,preview));verify(courses).findById(42);}
    @Test void nineArgumentConstructorSupportsAdminLookup(){assertMissing(new InstructorCourseService(courses,users,instructors,prerequisites,profiles,enrollments,pricing,preview,submissions));verify(courses).findById(42);}
    @Test void missingCoursePreventsCoInstructorRemoval(){InstructorCourseService service=new InstructorCourseService(courses,users,instructors,prerequisites,profiles);assertEquals("Course not found with id: 43",assertThrows(ResourceNotFoundException.class,()->service.removeCourseInstructor(actor("instructor"),43,2)).getMessage());verify(instructors,never()).delete(any());}
    @Test void missingCoInstructorMappingPreventsRemoval(){User owner=actor("instructor");Course course=new Course();course.setId(43);course.setInstructor(owner);when(courses.findById(43)).thenReturn(Optional.of(course));when(instructors.findByCourseIdAndInstructorId(43,2)).thenReturn(Optional.empty());InstructorCourseService service=new InstructorCourseService(courses,users,instructors,prerequisites,profiles);assertEquals("Instructor 2 is not associated with course 43",assertThrows(ResourceNotFoundException.class,()->service.removeCourseInstructor(owner,43,2)).getMessage());verify(instructors,never()).delete(any());}

}
