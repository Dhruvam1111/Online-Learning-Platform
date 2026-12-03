package com.olp.service;
import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.service.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ExamAttemptReviewServiceBatch65Test {
    private final ExamAttemptRepository attempts = mock(ExamAttemptRepository.class);
    private final ExamRepository exams = mock(ExamRepository.class);
    private final CourseRepository courses = mock(CourseRepository.class);
    private final ExamAttemptReviewService service = new ExamAttemptReviewService(attempts, mock(ExamAttemptReviewHistoryRepository.class), exams, courses, null, mock(UserRepository.class), null);
    private final User admin = new User("Admin", "admin@example.com", "hash", "admin");

    @Test void nullPrincipalIsRejected() {
        Authentication auth = mock(Authentication.class);
        assertThrows(InvalidCredentialsException.class, () -> service.resolveUser(auth));
        assertThrows(InvalidCredentialsException.class, () -> service.resolveUser(null));
    }
    @Test void missingUserCannotListAttempts() {
        assertThrows(InvalidCredentialsException.class, () -> service.getFlaggedAttempts(null, null, null, null));
    }
    @Test void nonexistentExamOrCourseCannotBeReviewed() {
        when(exams.findById(10)).thenReturn(Optional.empty());
        when(courses.findById(20)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getFlaggedAttempts(admin, null, 10, null));
        assertThrows(ResourceNotFoundException.class, () -> service.getFlaggedAttempts(admin, 20, null, null));
    }
    @Test void attemptDetailsAndHistoryValidateId() {
        assertThrows(IllegalArgumentException.class, () -> service.getAttemptReviewDetails(admin, null));
        assertThrows(IllegalArgumentException.class, () -> service.getReviewHistory(admin, null));
        when(attempts.findById(7)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getAttemptReviewDetails(admin, 7));
        assertThrows(ResourceNotFoundException.class, () -> service.getReviewHistory(admin, 7));
    }
    @Test void adminCanListFlaggedAttemptsAcrossCourses() {
        Course course = new Course(); course.setId(3);
        when(courses.findAll()).thenReturn(List.of(course));
        when(attempts.findFlaggedByCourseIds(List.of(3), null)).thenReturn(List.of());
        assertTrue(service.getFlaggedAttempts(admin, null, null, null).isEmpty());
        verify(attempts).findFlaggedByCourseIds(List.of(3), null);
    }
    @Test void instructorWithoutAssociationCannotReviewUnownedCourse() {
        Course course = new Course(); course.setId(3);
        User instructor = new User("Teacher", "teacher@example.com", "hash", "instructor"); instructor.setId(7);
        assertThrows(AccessDeniedException.class, () -> service.checkCourseAccess(instructor, course));
    }
}
