package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CoursePricingServiceBatch84Test {

    @Test void missingPriceDefaultsToFreeAndMissingEvaluationTimeIsAccepted() {
        CoursePricingService service=new CoursePricingService(null,null,null,null);
        Course course=mock(Course.class);
        var result=service.calculatePricing(course,null);
        assertEquals(new BigDecimal("0.00"),result.getBasePrice());
        assertEquals(new BigDecimal("0.00"),result.getFinalPayableAmount());
    }
    @Test void limitCannotBeReachedWithoutPersistedCourseId() {
        Course course=mock(Course.class);
        when(course.getEnrollmentLimit()).thenReturn(10);
        when(course.getId()).thenReturn(null);
        EnrollmentRepository repo=mock(EnrollmentRepository.class);
        assertFalse(new CoursePricingService(null,repo,null,null).isEnrollmentLimitReached(course));
        verifyNoInteractions(repo);
    }
    @Test void updateOfMissingCourseFailsBeforePricingChanges() {
        CourseRepository repo=mock(CourseRepository.class);
        when(repo.findById(12)).thenReturn(Optional.empty());
        var service=new CoursePricingService(repo,null,null,null);
        assertThrows(ResourceNotFoundException.class,()->service.updateCoursePricing(mock(User.class),12,new CoursePricingRequest()));
    }
}
