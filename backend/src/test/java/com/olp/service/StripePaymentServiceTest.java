package com.olp.service;

import com.olp.dto.CreatePaymentOrderRequest;
import com.olp.dto.PaymentOrderResponse;
import com.olp.dto.PaymentTransactionResponse;
import com.olp.entity.Course;
import com.olp.entity.Payment;
import com.olp.entity.User;
import com.olp.exception.ResourceNotFoundException;
import com.olp.repository.CourseRepository;
import com.olp.repository.EnrollmentRepository;
import com.olp.repository.InstructorEarningRepository;
import com.olp.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StripePaymentServiceTest {
    private CourseRepository courses;
    private EnrollmentRepository enrollments;
    private PaymentRepository payments;
    private StripePaymentService service;
    private User student;
    private Course course;

    @BeforeEach
    void setUp() {
        courses = mock(CourseRepository.class);
        enrollments = mock(EnrollmentRepository.class);
        payments = mock(PaymentRepository.class);
        service = new StripePaymentService(courses, enrollments, payments,
                mock(InstructorEarningRepository.class));
        student = new User("Student", "student@example.com", "hash", "student", "active");
        student.setId(1);
        course = new Course(student, "Java", "Description");
        course.setId(10);
        course.setPrice(new BigDecimal("499.00"));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void legacyCheckoutUsesCatalogPriceEvenForExistingEnrollment(boolean enrolled) {
        when(courses.findById(10)).thenReturn(Optional.of(course));
        when(enrollments.existsByStudentIdAndCourseId(1, 10)).thenReturn(enrolled);
        when(payments.save(any(Payment.class))).thenAnswer(inv -> {
            Payment p = inv.getArgument(0);
            p.setId(42);
            return p;
        });
        PaymentTransactionResponse result = service.createLocalPayment(student, 10, BigDecimal.ONE);
        assertEquals(42, result.getId());
        assertEquals(new BigDecimal("499.00"), result.getAmount());
        assertEquals("created", result.getStatus());
        assertEquals("INV-0000000042", result.getInvoiceNumber());
        assertTrue(result.getOrderId().startsWith("OLP-"));
        assertNotNull(result.getCreatedAt());
        verify(payments).save(any(Payment.class));
    }

    @Test
    void unknownCourseIsRejected() {
        assertThrows(ResourceNotFoundException.class,
                () -> service.createLocalPayment(student, 99, BigDecimal.ONE));
        verifyNoInteractions(payments, enrollments);
    }

    @Test
    void modernLifecycleIsUsedWhenAvailable() {
        PaymentService lifecycle = mock(PaymentService.class);
        ReflectionTestUtils.setField(service, "lifecycle", lifecycle);
        PaymentOrderResponse order = new PaymentOrderResponse();
        order.setOrderId("ORDER-1");
        when(lifecycle.createPaymentOrder(eq(student), any(CreatePaymentOrderRequest.class))).thenReturn(order);
        Payment payment = new Payment("ORDER-1", student, course, new BigDecimal("499.00"), "INR");
        payment.setId(9);
        LocalDateTime created = LocalDateTime.of(2026, 1, 1, 12, 0);
        payment.setCreatedAt(created);
        when(payments.findByOrderId("ORDER-1")).thenReturn(Optional.of(payment));
        PaymentTransactionResponse result = service.createLocalPayment(student, 10, BigDecimal.ONE);
        assertEquals("ORDER-1", result.getOrderId());
        assertEquals(created, result.getCreatedAt());
        assertEquals(10, result.getCourseId());
        assertEquals(1, result.getStudentId());
        verifyNoInteractions(courses, enrollments);
        verify(payments, never()).save(any(Payment.class));
    }
}
