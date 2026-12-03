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

class CoursePricingServiceBatch50CoverageTest {
    private final CourseRepository courses = mock(CourseRepository.class);
    private final CoursePricingService service = new CoursePricingService(courses,null,null,null);
    @Test void nullAndMissingCoursePricing() {
        assertThrows(IllegalArgumentException.class, () -> service.calculatePricing((Integer)null));
        assertThrows(ResourceNotFoundException.class, () -> service.calculatePricing(99));
        assertNull(service.calculatePricing((Course)null));
        assertFalse(service.isEnrollmentLimitReached((Integer)null));
        assertFalse(service.isEnrollmentLimitReached(99));
    }
    @Test void priceLookupUsesDefaultTax() {
        Course course = mock(Course.class); when(course.getPrice()).thenReturn(new BigDecimal("100"));
        when(courses.findById(1)).thenReturn(Optional.of(course));
        assertEquals(new BigDecimal("118.00"),service.calculatePricing(1).getFinalPayableAmount());
    }
    @Test void noEnrollmentRepositoryMeansLimitNotReached() {
        Course course = mock(Course.class); when(course.getEnrollmentLimit()).thenReturn(1);
        assertFalse(service.isEnrollmentLimitReached(course));
    }
    @Test void invalidUpdateInputsRejected() {
        User u = mock(User.class);
        assertThrows(AccessDeniedException.class, () -> service.updateCoursePricing(null,1,null));
        assertThrows(IllegalArgumentException.class, () -> service.updateCoursePricing(u,null,null));
        assertThrows(IllegalArgumentException.class, () -> service.updateCoursePricing(u,1,null));
        verifyNoInteractions(courses);
    }
    @Test void priceValidationBoundsAndMissingDiscountType() {
        var req = new CoursePricingRequest();
        req.setPrice(new BigDecimal("1000000.01"));
        assertThrows(IllegalArgumentException.class, () -> service.validatePricingRequest(req));
        req.setPrice(new BigDecimal("1.001"));
        assertThrows(IllegalArgumentException.class, () -> service.validatePricingRequest(req));
        req.setPrice(new BigDecimal("100")); req.setDiscountValue(BigDecimal.ONE);
        assertThrows(IllegalArgumentException.class, () -> service.validatePricingRequest(req));
    }
    @Test void nullPricingAndDiscountDefaults() {
        assertDoesNotThrow(() -> service.validatePricingRequest(null));
        assertDoesNotThrow(() -> service.applyPricing(null,null));
        Course course = mock(Course.class);
        var request = new CoursePricingRequest();
        request.setDiscountValue(null);
        service.applyPricing(course,request);
        verify(course).setDiscountValue(BigDecimal.ZERO);
    }
    @Test void adminCannotUpdatePendingReviewCourse() {
        User admin = mock(User.class); when(admin.getRole()).thenReturn("admin");
        Course course = mock(Course.class); when(course.getStatus()).thenReturn(CourseStatus.PENDING_REVIEW);
        when(courses.findById(1)).thenReturn(Optional.of(course));
        assertThrows(IllegalStateException.class, () -> service.updateCoursePricing(admin,1,new CoursePricingRequest()));
        verify(courses,never()).save(any(Course.class));
    }

}
