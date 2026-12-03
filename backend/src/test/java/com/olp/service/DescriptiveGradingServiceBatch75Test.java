package com.olp.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import java.util.*;
import java.time.*;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DescriptiveGradingServiceBatch75Test {
    private final CourseRepository courses = mock(CourseRepository.class);
    private final CourseInstructorRepository associations = mock(CourseInstructorRepository.class);
    private final DescriptiveGradingService service = new DescriptiveGradingService(
            mock(QuizAttemptAnswerRepository.class), mock(QuizAttemptRepository.class),
            mock(QuizRepository.class), courses, associations, mock(UserRepository.class));
    @Test void statusAliasesAndBlankInput() {
        assertNull(ReflectionTestUtils.invokeMethod(service,"parseEvaluationStatus", (Object)null));
        assertNull(ReflectionTestUtils.invokeMethod(service,"parseEvaluationStatus", "  "));
        assertNull(ReflectionTestUtils.invokeMethod(service,"parseEvaluationStatus", " all "));
        assertEquals(EvaluationStatus.MANUAL_GRADING_REQUIRED, ReflectionTestUtils.invokeMethod(service,"parseEvaluationStatus", "pending"));
        assertEquals(EvaluationStatus.EVALUATED_UNPUBLISHED, ReflectionTestUtils.invokeMethod(service,"parseEvaluationStatus", "graded"));
        assertThrows(IllegalArgumentException.class, () -> ReflectionTestUtils.invokeMethod(service,"parseEvaluationStatus", "invalid"));
    }
    @Test void courseListIgnoresDeletedAndInvalidAssociations() {
        User instructor = new User("Instructor", "i@example.com", "hash", "instructor", "active"); instructor.setId(7);
        Course active = mock(Course.class); when(active.getId()).thenReturn(11);
        Course deleted = mock(Course.class); when(deleted.getId()).thenReturn(12); when(deleted.isDeleted()).thenReturn(true);
        Course noId = mock(Course.class); when(noId.getId()).thenReturn(null);
        CourseInstructor missing = mock(CourseInstructor.class);
        CourseInstructor valid = mock(CourseInstructor.class); when(valid.getCourse()).thenReturn(active);
        when(courses.findByInstructorIdOrderByIdAsc(7)).thenReturn(Arrays.asList(null, noId, active, deleted));
        when(associations.findByInstructorId(7)).thenReturn(Arrays.asList(null, missing, valid));
        Set<Integer> ids = ReflectionTestUtils.invokeMethod(service,"resolveAndVerifyCourseIds", instructor, null);
        assertEquals(Set.of(11), ids);
    }
    @Test void nullAssociationListsAreTreatedAsEmpty() {
        User instructor = new User("Instructor", "i@example.com", "hash", "instructor", "active"); instructor.setId(7);
        when(courses.findByInstructorIdOrderByIdAsc(7)).thenReturn(null);
        when(associations.findByInstructorId(7)).thenReturn(null);
        Set<Integer> ids = ReflectionTestUtils.invokeMethod(service,"resolveAndVerifyCourseIds", instructor, null);
        assertTrue(ids.isEmpty());
    }
    @Test void deletedRequestedCourseIsNotFound() {
        Course deleted = mock(Course.class); when(deleted.isDeleted()).thenReturn(true);
        when(courses.findById(12)).thenReturn(Optional.of(deleted));
        User admin = new User("Admin", "a@example.com", "hash", "admin", "active");
        assertThrows(ResourceNotFoundException.class, () -> ReflectionTestUtils.invokeMethod(service,"resolveAndVerifyCourseIds", admin, 12));
    }
}
