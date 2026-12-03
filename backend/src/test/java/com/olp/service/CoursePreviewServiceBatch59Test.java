package com.olp.service;

import com.olp.entity.*;
import com.olp.repository.*;
import com.olp.dto.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import java.util.*;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CoursePreviewServiceBatch59Test {
    private final CourseRepository courses = mock(CourseRepository.class);
    private final CoursePreviewService service = new CoursePreviewService(courses, null, null, null, null,
            mock(UserRepository.class));

    private CoursePreviewResponse preview(Course course) {
        User admin = mock(User.class);
        when(admin.getRole()).thenReturn("admin");
        when(course.getId()).thenReturn(7);
        when(courses.findById(7)).thenReturn(Optional.of(course));
        return service.previewCourseAsStudent(admin, 7);
    }
    @Test void previewWithoutPricingServiceUsesRoundedBasePrice() {
        Course course = mock(Course.class);
        when(course.getPrice()).thenReturn(new BigDecimal("19.995"));
        when(course.getDiscountValue()).thenReturn(new BigDecimal("1.235"));
        CoursePreviewResponse response = preview(course);
        assertEquals(new BigDecimal("20.00"), response.getPrice());
        assertEquals(new BigDecimal("20.00"), response.getFinalPayableAmount());
        assertEquals(new BigDecimal("1.24"), response.getDiscountValue());
        assertTrue(response.isReadOnly());
        assertFalse(response.isCanEnroll());
        assertFalse(response.isProgressTrackingEnabled());
    }
    @Test void absentModulesAndPriceHaveDefaults() {
        Course course = mock(Course.class);
        when(course.getModules()).thenReturn(null);
        when(course.isFree()).thenReturn(true);
        CoursePreviewResponse response = preview(course);
        assertEquals(new BigDecimal("0.00"), response.getFinalPayableAmount());
        assertEquals(new BigDecimal("0.00"), response.getDiscountValue());
        assertEquals(0, response.getTotalModules());
        assertTrue(response.getMissingContentWarnings().contains("Course has no modules or lectures configured"));
    }
    @Test void missingSectionsAndLessonsYieldEmptyCollections() {
        Course course = mock(Course.class);
        CourseModule empty = mock(CourseModule.class);
        CourseModule populated = mock(CourseModule.class);
        CourseSection section = mock(CourseSection.class);
        when(empty.getSections()).thenReturn(null);
        when(populated.getSections()).thenReturn(List.of(section));
        when(section.getLessons()).thenReturn(null);
        when(course.getModules()).thenReturn(List.of(empty, populated));
        CoursePreviewResponse response = preview(course);
        assertEquals(2, response.getTotalModules());
        assertEquals(1, response.getTotalSections());
        assertEquals(0, response.getTotalLessons());
    }
}
