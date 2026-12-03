package com.olp.controller;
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

class InstructorCourseControllerBatch65Test {
    private final InstructorCourseService courses = mock(InstructorCourseService.class);
    private final CourseCompletionService completion = mock(CourseCompletionService.class);
    private final DescriptiveGradingService grading = mock(DescriptiveGradingService.class);
    private final Authentication auth = mock(Authentication.class);
    private final User instructor = new User("Teacher", "teacher@example.com", "hash", "instructor");
    private final InstructorCourseController controller = new InstructorCourseController(courses, completion, grading);

    @BeforeEach void setup() {
        instructor.setId(7);
        when(courses.resolveUser(auth)).thenReturn(instructor);
    }
    @Test void completionEndpointsWithoutOptionalServiceReturn404() {
        var limited = new InstructorCourseController(courses);
        assertEquals(404, limited.getCompletionCriteria(auth, 2).getStatusCode().value());
        assertEquals(404, limited.configureCompletionCriteria(auth, 2, null).getStatusCode().value());
        assertEquals(404, limited.evaluateStudentCompletion(auth, 2, 8).getStatusCode().value());
        assertEquals(404, limited.getCourseCertificates(auth, 2, null, null, null, null, null, null).getStatusCode().value());
        assertEquals(404, limited.getCourseGradingQueue(auth, 2, null, null, null, null).getStatusCode().value());
    }
    @Test void evaluationDelegatesWithStudentAndCourseIds() {
        assertEquals(200, controller.evaluateStudentCompletion(auth, 2, 8).getStatusCode().value());
        verify(completion).evaluate(8, 2);
    }
    @Test void certificatesListUsesAlternateDates() {
        var expected = List.<CertificateResponse>of();
        when(completion.getIssuedCertificatesList(instructor, 2, "2026-01-01", "2026-02-01")).thenReturn(expected);
        assertSame(expected, controller.getCourseCertificates(auth, 2, null, "2026-01-01", null, "2026-02-01", null, null).getBody());
    }
    @Test void certificatePaginationDefaultsAndPrimaryDates() {
        assertEquals(200, controller.getCourseCertificates(auth, 2, "2026-01-01", "ignored", "2026-02-01", "ignored", null, 5).getStatusCode().value());
        verify(completion).getIssuedCertificates(instructor, 2, "2026-01-01", "2026-02-01", 0, 5);
        controller.getCourseCertificates(auth, 2, null, null, null, null, 3, null);
        verify(completion).getIssuedCertificates(instructor, 2, null, null, 3, 10);
    }
    @Test void gradingListDelegates() {
        var expected = List.<DescriptiveSubmissionResponse>of();
        when(grading.getGradingQueue(instructor, 2, 3, "PENDING")).thenReturn(expected);
        assertSame(expected, controller.getCourseGradingQueue(auth, 2, 3, "PENDING", null, null).getBody());
    }
    @Test void gradingPaginationUsesDefaults() {
        controller.getCourseGradingQueue(auth, 2, null, null, null, 4);
        verify(grading).getGradingQueuePaged(instructor, 2, null, null, 0, 4);
        controller.getCourseGradingQueue(auth, 2, null, null, 3, null);
        verify(grading).getGradingQueuePaged(instructor, 2, null, null, 3, 20);
    }
    @Test void otherInstructorIdsAreDenied() {
        assertThrows(AccessDeniedException.class, () -> controller.getMyCourses(auth, null, null, 0, 10, 8, null));
        assertThrows(AccessDeniedException.class, () -> controller.getMyCourses(auth, null, null, 0, 10, 7, 8));
    }
}
