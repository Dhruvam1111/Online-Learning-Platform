package com.olp.service;
import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.repository.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InstructorCourseServiceBatch69Test {
    private final CourseRepository repo=mock(CourseRepository.class);
    private final InstructorCourseService service=new InstructorCourseService(repo,mock(UserRepository.class));
    private final User owner=new User("Teacher","t@example.test","hash","instructor");
    private Course owned(CourseStatus status) {
        owner.setId(7); Course c=new Course(owner,"Java","Description",status); c.setId(9);
        when(repo.findById(9)).thenReturn(Optional.of(c)); return c;
    }
    @Test void fallbackPricingReadsAndUpdatesCourse() {
        Course c=owned(CourseStatus.DRAFT); c.setPrice(new BigDecimal("100"));
        CoursePricingResponse initial=service.getCoursePricing(owner,9);
        assertEquals(new BigDecimal("100"),initial.getBasePrice()); assertFalse(initial.isFree());
        CoursePricingRequest request=new CoursePricingRequest(); request.setPrice(new BigDecimal("250")); request.setDiscountValue(null); request.setEnrollmentLimit(20);
        when(repo.save(c)).thenReturn(c);
        CoursePricingResponse result=service.updateCoursePricing(owner,9,request);
        assertEquals(new BigDecimal("250"),result.getBasePrice()); assertEquals(BigDecimal.ZERO,c.getDiscountValue()); assertEquals(20,result.getEnrollmentLimit());
        request.setPrice(null); assertEquals(new BigDecimal("250"),service.updateCoursePricing(owner,9,request).getBasePrice());
    }
    @Test void fallbackPricingRejectsPendingReview() {
        owned(CourseStatus.PENDING_REVIEW);
        assertThrows(IllegalStateException.class,()->service.updateCoursePricing(owner,9,new CoursePricingRequest()));
        verify(repo,never()).save(any());
    }
    @Test void fallbackPreviewIsReadOnly() {
        owned(CourseStatus.DRAFT);
        CoursePreviewResponse result=service.previewCourseAsStudent(owner,9);
        assertEquals(9,result.getId()); assertEquals("Java",result.getTitle()); assertTrue(result.isPreview()); assertTrue(result.isReadOnly()); assertFalse(result.isCanEnroll()); assertFalse(result.isProgressTrackingEnabled()); verify(repo,never()).save(any());
    }
    @Test void missingSubmissionServiceRejectsReviewOperations() {
        owner.setId(7);
        assertThrows(IllegalStateException.class,()->service.getCourseReviewStatus(owner,9));
        assertThrows(IllegalStateException.class,()->service.resubmitCourse(owner,9,null));
        assertThrows(IllegalStateException.class,()->service.submitCourseForReview(owner,9,null));
        assertThrows(IllegalStateException.class,()->service.getCourseSubmissions(owner,9));
        verifyNoInteractions(repo);
    }
}
