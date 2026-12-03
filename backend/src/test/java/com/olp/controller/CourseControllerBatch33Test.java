package com.olp.controller;
import com.olp.dto.*;
import com.olp.dto.PaymentSimulationDtos.*;
import com.olp.entity.User;
import com.olp.service.*;
import java.util.*;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.data.domain.*;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CourseControllerBatch33Test {
    final CourseCatalogService catalog = mock(CourseCatalogService.class);
    final CoursePreviewService preview = mock(CoursePreviewService.class);
    final CourseSubmissionService submission = mock(CourseSubmissionService.class);
    final CourseCompletionService completion = mock(CourseCompletionService.class);
    final Authentication auth = mock(Authentication.class);
    final User user = mock(User.class);
    final CourseController controller = new CourseController(catalog, preview, submission, completion);
    void authenticated() {
        when(catalog.resolveUser(auth)).thenReturn(user);
        when(user.getId()).thenReturn(7);
    }

    @Test void catalogList() {
        when(catalog.resolveUserOptional(auth)).thenReturn(user);
        var expected = List.<PublicCourseResponse>of(mock(PublicCourseResponse.class));
        when(catalog.getPublishedCourses("java",user)).thenReturn(expected);
        assertSame(expected,controller.getCourses("java",auth).getBody());
    }
    @Test void paginatedCatalog() {
        var page = new PageImpl<>(List.of(mock(PublicCourseResponse.class)));
        var pageable = PageRequest.of(0,10);
        when(catalog.resolveUserOptional(auth)).thenReturn(user);
        when(catalog.getPublishedCourses(null,user,pageable)).thenReturn(page);
        assertSame(page,controller.getCoursesPaginated(null,pageable,auth).getBody());
    }
    @Test void courseDetail() {
        when(catalog.resolveUserOptional(auth)).thenReturn(user);
        var expected = mock(CourseDetailResponse.class);
        when(catalog.getCourseDetail(4,user)).thenReturn(expected);
        assertSame(expected,controller.getCourseDetail(4,auth).getBody());
    }
    @Test void instructors() {
        var expected = List.of(mock(CourseInstructorResponse.class));
        when(catalog.resolveUserOptional(auth)).thenReturn(user);
        when(catalog.getCourseInstructors(4,user)).thenReturn(expected);
        assertSame(expected,controller.getCourseInstructors(4,auth).getBody());
    }
    @Test void lectures() {
        var expected = List.of(mock(LectureResponse.class));
        when(catalog.resolveUserOptional(auth)).thenReturn(user);
        when(catalog.getCourseLectures(4,user)).thenReturn(expected);
        assertSame(expected,controller.getCourseLectures(4,auth).getBody());
    }
    @Test void optionalServicesAbsent() {
        var c = new CourseController(catalog);
        when(catalog.resolveUser(auth)).thenReturn(user);
        assertNull(c.previewCourse(4,auth).getBody());
        assertThrows(IllegalStateException.class,()->c.submitCourse(4,null,auth));
        assertThrows(IllegalStateException.class,()->c.resubmitCourse(4,null,auth));
        assertThrows(IllegalStateException.class,()->c.getSubmissions(4,auth));
        assertThrows(IllegalStateException.class,()->c.getReviewStatus(4,auth));
        assertEquals(404,c.checkCertificateEligibility(4,auth).getStatusCode().value());
        assertEquals(404,c.claimCertificate(4,auth).getStatusCode().value());
        assertEquals(404,c.verifyCertificate("code").getStatusCode().value());
    }
    @Test void defaultSubmissionRequests() {
        when(catalog.resolveUser(auth)).thenReturn(user);
        var expected = mock(CourseSubmissionResponse.class);
        when(submission.submitCourseForReview(eq(user),eq(4),any(CourseSubmissionRequest.class))).thenReturn(expected);
        when(submission.resubmitCourse(eq(user),eq(4),any(CourseSubmissionRequest.class))).thenReturn(expected);
        var c = new CourseController(catalog,preview,submission);
        assertSame(expected,c.submitCourse(4,null,auth).getBody());
        assertSame(expected,c.resubmitCourse(4,null,auth).getBody());
        verify(submission).submitCourseForReview(eq(user),eq(4),notNull());
        verify(submission).resubmitCourse(eq(user),eq(4),notNull());
    }
    @Test void certificateOperations() {
        authenticated();
        var result = mock(CompletionEvaluationResult.class);
        var certificate = mock(CertificateResponse.class);
        when(completion.evaluate(7,4)).thenReturn(result);
        when(completion.issueCertificate(7,4)).thenReturn(certificate);
        when(completion.verifyCertificate("code")).thenReturn(certificate);
        assertSame(result,controller.checkCertificateEligibility(4,auth).getBody());
        assertSame(certificate,controller.claimCertificate(4,auth).getBody());
        assertSame(certificate,controller.verifyCertificate("code").getBody());
    }

}
