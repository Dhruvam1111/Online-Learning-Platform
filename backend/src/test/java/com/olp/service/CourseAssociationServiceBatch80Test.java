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

class CourseAssociationServiceBatch80Test {
    private final CourseAssociationRequestRepository requests = mock(CourseAssociationRequestRepository.class);
    private final CourseRepository courses = mock(CourseRepository.class);
    private final CourseAssociationService service = new CourseAssociationService(requests, null, courses, null, mock(EmailService.class));
    @Test void unknownCourseCannotListInstructors() {
        User admin = mock(User.class); when(admin.getRole()).thenReturn("admin");
        when(courses.findById(99)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getCourseInstructorsForAdmin(admin,99));
    }
    @Test void missingAssociationRequestRejected() {
        User instructor = mock(User.class); when(instructor.getRole()).thenReturn("instructor"); when(instructor.getAccountStatus()).thenReturn("active");
        when(requests.findByIdWithDetails(99)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getMyRequestById(instructor,99));
    }
    @Test void nullPrincipalRejected() {
        assertThrows(InvalidCredentialsException.class, () -> service.resolveUser(mock(Authentication.class)));
    }
}
