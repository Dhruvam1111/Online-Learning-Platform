package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import com.olp.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CourseCatalogServiceBatch87Test {

    private final CourseRepository courses=mock(CourseRepository.class);
    private final EnrollmentRepository enrollments=mock(EnrollmentRepository.class);
    private final CourseCatalogService service=new CourseCatalogService(courses,null,null,null,enrollments,null);
    @Test void missingCourseInstructorListIsRejected() {
        when(courses.findById(15)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getCourseInstructors(15,null));
    }
    @Test void fullCourseRejectsEnrollmentBeforeSave() {
        User student=new User(); student.setId(4); student.setRole("student");
        Course course=new Course(); course.setId(15); course.setStatus(CourseStatus.PUBLISHED); course.setEnrollmentLimit(2);
        when(courses.findById(15)).thenReturn(Optional.of(course));
        when(enrollments.countByCourseId(15)).thenReturn(2L);
        assertThrows(IllegalStateException.class, () -> service.enrollCourse(student,15));
        verify(enrollments,never()).save(any(Enrollment.class));
    }
    @Test void deletedAndDraftCoursesDoNotExposeContent() {
        User student=new User(); student.setId(4); student.setRole("student");
        Course course=new Course(); course.setStatus(CourseStatus.PUBLISHED); course.setDeleted(true);
        assertEquals(Boolean.FALSE,ReflectionTestUtils.<Boolean>invokeMethod(service,"canViewContent",course,student));
        course.setDeleted(false); course.setStatus(CourseStatus.DRAFT);
        assertEquals(Boolean.FALSE,ReflectionTestUtils.<Boolean>invokeMethod(service,"canViewContent",course,student));
        verifyNoInteractions(enrollments);
    }

}
