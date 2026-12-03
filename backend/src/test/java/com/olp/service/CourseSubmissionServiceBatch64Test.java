package com.olp.service;

import com.olp.entity.*;
import com.olp.repository.*;
import com.olp.exception.InvalidCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CourseSubmissionServiceBatch64Test {
    private final UserRepository users = mock(UserRepository.class);
    private final CourseRepository courses = mock(CourseRepository.class);
    private final CourseSubmissionService service = new CourseSubmissionService(
            courses, mock(CourseSubmissionRepository.class), null, null, null, null, users);

    @Test
    void nullAuthenticationRejected() {
        assertThrows(InvalidCredentialsException.class, () -> service.resolveUser(null));
        verifyNoInteractions(users);
    }
    @Test
    void nullPrincipalRejected() {
        Authentication auth = mock(Authentication.class);
        assertThrows(InvalidCredentialsException.class, () -> service.resolveUser(auth));
        verifyNoInteractions(users);
    }
    @Test
    void entityPrincipalReturnedDirectly() {
        User user = mock(User.class);
        assertSame(user, service.resolveUser(new UsernamePasswordAuthenticationToken(user, null)));
        verifyNoInteractions(users);
    }
    @Test
    void emailPrincipalResolvedFromRepository() {
        User user = mock(User.class);
        when(users.findByEmail("teacher@example.com")).thenReturn(Optional.of(user));
        assertSame(user, service.resolveUser(new UsernamePasswordAuthenticationToken("teacher@example.com", null)));
        verify(users).findByEmail("teacher@example.com");
    }
    @Test
    void unknownEmailRejected() {
        when(users.findByEmail("missing@example.com")).thenReturn(Optional.empty());
        assertThrows(InvalidCredentialsException.class,
                () -> service.resolveUser(new UsernamePasswordAuthenticationToken("missing@example.com", null)));
    }
    @Test
    void nullCourseIdRejectedForAllSubmissionOperations() {
        User admin = mock(User.class);
        when(admin.getRole()).thenReturn("admin");
        assertThrows(IllegalArgumentException.class, () -> service.submitCourseForReview(admin, null, null));
        assertThrows(IllegalArgumentException.class, () -> service.getReviewStatus(admin, null));
        assertThrows(IllegalArgumentException.class, () -> service.resubmitCourse(admin, null, null));
        verifyNoInteractions(courses);
    }
    @Test
    void rereviewRequiresPersistedCourse() {
        User admin = mock(User.class);
        when(admin.getRole()).thenReturn("admin");
        assertThrows(IllegalArgumentException.class, () -> service.triggerReReview(admin, null, "changed"));
        assertThrows(IllegalArgumentException.class, () -> service.triggerReReview(admin, new Course(), "changed"));
        verifyNoInteractions(courses);
    }
}
