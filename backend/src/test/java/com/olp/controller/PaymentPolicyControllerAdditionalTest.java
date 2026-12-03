package com.olp.controller;

import com.olp.dto.*;
import com.olp.dto.PaymentSimulationDtos.*;
import com.olp.entity.*;
import com.olp.service.*;
import com.olp.repository.CourseRepository;
import com.olp.exception.InvalidCredentialsException;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentPolicyControllerAdditionalTest {
    private final PaymentPolicyService service = mock(PaymentPolicyService.class);
    private final CourseRepository courses = mock(CourseRepository.class);
    private final User user = mock(User.class);
    private final PaymentPolicyController controller = new PaymentPolicyController(service, courses);
    private final Map<String,Object> result = Map.of("price", BigDecimal.TEN);
    private final CoursePaymentPolicyUpdateRequest request = new CoursePaymentPolicyUpdateRequest(BigDecimal.TEN, BigDecimal.ONE);
    @Test void courseRejectsNull() {
        assertThrows(IllegalArgumentException.class, () -> controller.course(user, 1, null));
        verifyNoInteractions(service, courses);
    }
    @Test void courseRejectsMissingRepository() {
        assertThrows(IllegalArgumentException.class, () -> new PaymentPolicyController(service).course(user, 1, request));
        verifyNoInteractions(service);
    }
    @Test void courseRejectsUnknownCourse() {
        when(courses.existsById(1)).thenReturn(false);
        assertThrows(IllegalArgumentException.class, () -> controller.course(user, 1, request));
        verifyNoInteractions(service);
    }
    @Test void courseUpdatesPrice() {
        when(courses.existsById(1)).thenReturn(true);
        when(service.updateCourse(user, 1, BigDecimal.TEN, BigDecimal.ONE)).thenReturn(result);
        assertSame(result, controller.course(user, 1, request));
    }
    @Test void quoteRejectsMissingRepository() {
        assertThrows(IllegalArgumentException.class, () -> new PaymentPolicyController(service).quote(1));
    }
    @Test void quoteRejectsUnknownCourse() {
        when(courses.findById(1)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> controller.quote(1));
    }
    @Test void quoteReturnsPrice() {
        var course = new Course();
        when(courses.findById(1)).thenReturn(Optional.of(course));
        when(service.price(course)).thenReturn(BigDecimal.TEN);
        assertEquals(Map.of("amount", BigDecimal.TEN, "currency", "INR", "taxInclusive", true), controller.quote(1));
    }
    @Test void catalogWithoutRepositoryIsEmpty() {
        assertTrue(new PaymentPolicyController(service).catalog().isEmpty());
    }
    @Test void catalogOnlyIncludesPublishedCourses() {
        var published = new Course();
        published.setId(1);
        published.setStatus(CourseStatus.PUBLISHED);
        var unpublished = mock(Course.class);
        when(unpublished.getStatus()).thenReturn(null);
        when(courses.findAll()).thenReturn(List.of(published, unpublished));
        when(service.price(published)).thenReturn(BigDecimal.TEN);
        assertEquals(List.of(Map.of("courseId", 1, "amount", BigDecimal.TEN, "currency", "INR", "taxInclusive", true)), controller.catalog());
        verify(service, never()).price(unpublished);
    }
    @Test void currentDelegates() {
        when(service.current()).thenReturn(result);
        assertSame(result, controller.current());
    }
    @Test void updateRejectsNull() {
        assertThrows(IllegalArgumentException.class, () -> controller.update(user, null));
        verifyNoInteractions(service);
    }
    @Test void updateDelegates() {
        var request = new PaymentPolicyUpdateRequest(BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.TEN);
        when(service.update(user, BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.TEN)).thenReturn(result);
        assertSame(result, controller.update(user, request));
    }
}
