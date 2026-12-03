package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.*;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ExamRandomizationServiceBatch80Test {
    private final ExamRepository exams = mock(ExamRepository.class);
    private final CourseRepository courses = mock(CourseRepository.class);
    private final ExamRandomizationService service = new ExamRandomizationService(exams, null, null, courses, null, null);
    @Test void missingExamRejectedForBlueprintAndPreview() {
        User admin = mock(User.class); when(admin.getRole()).thenReturn("admin");
        when(exams.findById(44)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.configureBlueprint(admin, 44, null));
        assertThrows(ResourceNotFoundException.class, () -> service.previewExamSets(admin, 44, null, null));
    }
    @Test void missingCourseRejectedForInstructor() {
        User instructor = mock(User.class); when(instructor.getRole()).thenReturn("instructor");
        when(courses.findById(44)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.verifyCourseAssociation(44, instructor));
    }
    @Test void instructorCannotManageUnownedCourse() {
        User instructor = mock(User.class); when(instructor.getRole()).thenReturn("instructor");
        Course course = mock(Course.class);
        when(courses.findById(44)).thenReturn(Optional.of(course));
        assertThrows(AccessDeniedException.class, () -> service.verifyCourseAssociation(44, instructor));
    }
}
