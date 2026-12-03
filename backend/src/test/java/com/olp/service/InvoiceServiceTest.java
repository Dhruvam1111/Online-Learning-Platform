package com.olp.service;

import com.olp.dto.InvoiceResponse;
import com.olp.entity.Course;
import com.olp.entity.Payment;
import com.olp.entity.User;
import com.olp.exception.ResourceNotFoundException;
import com.olp.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InvoiceServiceTest {
    private PaymentRepository repository;
    private InvoiceService service;
    private User student, instructor, admin, stranger;
    private Course course;
    private Payment payment;

    private User user(int id, String role, String name) {
        User u = new User(name, "user" + id + "@example.com", "hash", role, "active");
        u.setId(id);
        return u;
    }

    @BeforeEach
    void setUp() {
        repository = mock(PaymentRepository.class);
        service = new InvoiceService(repository);
        student = user(1, "student", "Student <One>");
        instructor = user(2, "instructor", "Teacher");
        admin = user(3, "admin", "Admin");
        stranger = user(4, "student", "Other");
        course = new Course(instructor, "Java & Spring", "Description");
        course.setId(10);
        payment = new Payment("ORDER-1", student, course, new BigDecimal("118.00"), "INR");
        payment.setId(7);
        payment.setInvoiceNumber("INV-1");
        payment.setPaymentId("PAY-1");
        payment.setPaymentMethod("UPI");
        payment.setWalletAmountUsed(BigDecimal.ZERO);
        payment.setCreatedAt(LocalDateTime.of(2026, 1, 1, 12, 0));
    }

    private void found() {
        when(repository.findByOrderId("ORDER-1")).thenReturn(Optional.of(payment));
    }

    @Test
    void ownerCanReadInvoiceAndTaxIsCorrect() {
        found();
        InvoiceResponse result = service.getInvoiceData(student, " ORDER-1 ");
        assertEquals("INV-1", result.getInvoiceNumber());
        assertEquals("PAY-1", result.getPaymentId());
        assertEquals("Teacher", result.getInstructorName());
        assertEquals(new BigDecimal("100.00"), result.getBaseAmount());
        assertEquals(new BigDecimal("18.00"), result.getGstAmount());
        assertEquals(new BigDecimal("118.00"), result.getTotalAmount());
    }

    @Test
    void adminCanFindCaseInsensitiveOrder() {
        when(repository.findByOrderIdIgnoreCase("order-1")).thenReturn(Optional.of(payment));
        assertEquals("ORDER-1", service.getInvoiceData(admin, "order-1").getOrderId());
    }

    @Test
    void instructorCanFindInvoiceNumber() {
        when(repository.findByInvoiceNumber("INV-1")).thenReturn(Optional.of(payment));
        assertEquals("INV-1", service.getInvoiceData(instructor, "INV-1").getInvoiceNumber());
    }

    @Test
    void ownerCanFindPaymentId() {
        when(repository.findByPaymentId("PAY-1")).thenReturn(Optional.of(payment));
        assertEquals("PAY-1", service.getInvoiceData(student, "PAY-1").getPaymentId());
    }

    @Test
    void missingAndNullIdentifiersAreRejected() {
        assertThrows(ResourceNotFoundException.class, () -> service.getInvoiceData(student, "unknown"));
        assertThrows(ResourceNotFoundException.class, () -> service.getInvoiceData(student, null));
        verify(repository).findByOrderId("");
    }

    @Test
    void missingAuthenticationAndUnrelatedUserAreRejected() {
        found();
        assertThrows(AccessDeniedException.class, () -> service.getInvoiceData(null, "ORDER-1"));
        assertThrows(AccessDeniedException.class, () -> service.getInvoiceData(stranger, "ORDER-1"));
    }

    @Test
    void orphanedPaymentIsNotAccessibleToStranger() {
        found();
        payment.setStudent(null);
        payment.setCourse(null);
        assertThrows(AccessDeniedException.class, () -> service.getInvoiceData(stranger, "ORDER-1"));
    }

    @Test
    void invoiceDefaultsAreUsedWhenFieldsAreMissing() {
        found();
        payment.setInvoiceNumber(null);
        payment.setPaymentId(null);
        payment.setWalletAmountUsed(null);
        course.setInstructor(null);
        InvoiceResponse result = service.getInvoiceData(student, "ORDER-1");
        assertEquals("INV-2026-7", result.getInvoiceNumber());
        assertEquals("PENDING", result.getPaymentId());
        assertEquals("Platform Instructor", result.getInstructorName());
        assertEquals(new BigDecimal("118.00"), result.getTotalAmount());
    }

    @Test
    void taxPolicyAndWalletAmountAreApplied() {
        found();
        PaymentPolicyService policies = mock(PaymentPolicyService.class);
        Map<String, Object> policy = Map.of("taxRate", new BigDecimal("0.20"));
        when(policies.forOrder("ORDER-1")).thenReturn(policy);
        when(policies.value(policy, "taxRate")).thenReturn(new BigDecimal("0.20"));
        ReflectionTestUtils.setField(service, "policies", policies);
        payment.setWalletAmountUsed(new BigDecimal("2.00"));
        InvoiceResponse result = service.getInvoiceData(student, "ORDER-1");
        assertEquals(new BigDecimal("120.00"), result.getTotalAmount());
        assertEquals(new BigDecimal("100.00"), result.getBaseAmount());
        assertEquals(new BigDecimal("20.00"), result.getGstAmount());
    }

    @Test
    void printableInvoiceEscapesHtmlAndHandlesNullMethod() {
        found();
        payment.setPaymentMethod(null);
        String html = service.generateInvoiceHtml(student, "ORDER-1");
        assertTrue(html.contains("INV-1"));
        assertTrue(html.contains("Student &lt;One&gt;"));
        assertTrue(html.contains("Java &amp; Spring"));
        assertTrue(html.contains("118.00"));
        assertFalse(html.contains("Student <One>"));
    }
}
