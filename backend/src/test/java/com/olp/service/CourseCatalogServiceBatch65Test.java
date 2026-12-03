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
import java.math.BigDecimal;
class CourseCatalogServiceBatch65Test {
    private final CourseRepository courses = mock(CourseRepository.class);
    private final CertificateRepository certificates = mock(CertificateRepository.class);
    private final CourseCatalogService basic = new CourseCatalogService(courses, null, null, null, null, null);
    private final CourseCatalogService full = new CourseCatalogService(courses, null, null, null, null, null, null, null, null, certificates);

    private Course published() {
        Course course = new Course();
        course.setId(3);
        course.setTitle("Algorithms");
        course.setStatus(CourseStatus.PUBLISHED);
        when(courses.findById(3)).thenReturn(Optional.of(course));
        return course;
    }
    @Test void pricingFallbackUsesStoredPrice() {
        Course course = published();
        course.setPrice(new BigDecimal("199.00"));
        course.setEnrollmentLimit(30);
        var price = basic.getCoursePricing(3);
        assertEquals(3, price.getCourseId());
        assertEquals("Algorithms", price.getCourseTitle());
        assertEquals(course.getPrice(), price.getBasePrice());
        assertEquals(course.getPrice(), price.getInstructorPrice());
        assertEquals(30, price.getEnrollmentLimit());
    }
    @Test void pricingFallbackUsesZeroForMissingPrice() {
        Course course = published();
        course.setPrice(null);
        var price = basic.getCoursePricing(3);
        assertEquals(BigDecimal.ZERO, price.getBasePrice());
        assertEquals(BigDecimal.ZERO, price.getInstructorPrice());
    }
    @Test void missingCourseRejectsPricingAndCertificates() {
        when(courses.findById(4)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> basic.getCoursePricing(4));
        assertThrows(ResourceNotFoundException.class, () -> basic.getCourseCertificates(4, null));
    }
    @Test void certificateEndpointsHandleMissingOptionalRepository() {
        published();
        assertTrue(basic.getCourseCertificates(3, null).isEmpty());
        assertTrue(basic.getStudentCertificates(new User()).isEmpty());
        assertTrue(full.getStudentCertificates(null).isEmpty());
    }
    @Test void publishedCourseCertificatesDelegate() {
        published();
        when(certificates.findByCourseId(3)).thenReturn(List.of());
        assertTrue(full.getCourseCertificates(3, null).isEmpty());
        verify(certificates).findByCourseId(3);
    }
    @Test void deletedCourseCannotExposeCertificates() {
        published().setDeleted(true);
        assertThrows(AccessDeniedException.class, () -> full.getCourseCertificates(3, null));
        verifyNoInteractions(certificates);
    }
    @Test void intermediateConstructorsSupportFallbackPricing() {
        published();
        var withAssociation = new CourseCatalogService(courses, null, null, null, null, null, null);
        var withProfile = new CourseCatalogService(courses, null, null, null, null, null, null, null);
        assertEquals(3, withAssociation.getCoursePricing(3).getCourseId());
        assertEquals(3, withProfile.getCoursePricing(3).getCourseId());
    }
}
