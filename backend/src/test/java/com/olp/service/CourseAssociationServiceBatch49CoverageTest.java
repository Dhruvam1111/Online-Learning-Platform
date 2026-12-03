package com.olp.service;

import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.exception.*;
import com.olp.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.context.ApplicationEventPublisher;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class CourseAssociationServiceBatch49CoverageTest {
    private final CourseAssociationRequestRepository requests = mock(CourseAssociationRequestRepository.class);
    private final CourseInstructorRepository instructors = mock(CourseInstructorRepository.class);
    private final CourseRepository courses = mock(CourseRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final CourseAssociationService service = new CourseAssociationService(requests,instructors,courses,users);
    private User user(String role) {
        User u = mock(User.class); when(u.getRole()).thenReturn(role); when(u.getAccountStatus()).thenReturn("active"); when(u.getId()).thenReturn(7); return u;
    }
    @Test void resolvePrincipalAndEmail() {
        Authentication auth = mock(Authentication.class); User u = user("instructor");
        when(auth.getPrincipal()).thenReturn(u); assertSame(u, service.resolveUser(auth));
        when(auth.getPrincipal()).thenReturn("email"); when(auth.getName()).thenReturn("email");
        when(users.findByEmail("email")).thenReturn(Optional.of(u)); assertSame(u,service.resolveUser(auth));
        when(users.findByEmail("email")).thenReturn(Optional.empty()); assertThrows(InvalidCredentialsException.class, () -> service.resolveUser(auth));
        assertThrows(InvalidCredentialsException.class, () -> service.resolveUser(null));
    }
    @Test void missingCourseIdAndLongMessageRejected() {
        User u = user("instructor");
        assertThrows(IllegalArgumentException.class, () -> service.submitAssociationRequest(u,null,null));
        var request = new CourseAssociationRequestDto(); request.setMessage("a".repeat(1001));
        assertThrows(IllegalArgumentException.class, () -> service.submitAssociationRequest(u,1,request));
        verifyNoInteractions(courses);
    }
    @Test void listOwnRequestsWithoutFilter() {
        assertTrue(service.getMyRequests(user("instructor")," ").isEmpty());
        verify(requests).findByInstructorIdOrderByCreatedAtDesc(7);
    }
    @Test void adminListsFilteredAndUnfilteredRequests() {
        User admin = user("admin");
        assertTrue(service.getRequestsForAdmin(admin,null).isEmpty());
        assertTrue(service.getRequestsForAdmin(admin,"PENDING").isEmpty());
        verify(requests).findAllWithDetailsOrderByCreatedAtDesc();
        verify(requests).findByStatusOrderByCreatedAtDesc(AssociationRequestStatus.PENDING);
    }
    @Test void invalidIdsAndUnauthenticatedAdminRejected() {
        assertThrows(IllegalArgumentException.class, () -> service.getMyRequestById(user("instructor"),null));
        assertThrows(IllegalArgumentException.class, () -> service.getCourseInstructorsForAdmin(user("admin"),null));
        assertThrows(InvalidCredentialsException.class, () -> service.getRequestsForAdmin(null,null));
    }

}
