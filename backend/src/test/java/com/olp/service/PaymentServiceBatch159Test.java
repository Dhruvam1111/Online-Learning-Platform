package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import com.olp.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.mock.web.MockMultipartFile;
import org.mockito.ArgumentCaptor;
import java.util.*;
import java.time.*;
import java.sql.ResultSet;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class PaymentServiceBatch159Test {

    final PaymentRepository payments=mock(PaymentRepository.class);
    final PaymentService service=new PaymentService(payments,mock(CourseRepository.class),mock(EnrollmentRepository.class),mock(InstructorEarningRepository.class),mock(CouponService.class),mock(EmailService.class),mock(InvoiceService.class),mock(UserRepository.class));
    @Test void simulationReturnsExistingSuccessfulTransactionWithoutChargingAgain(){
        User student=new User();student.setId(7);student.setName("Student");student.setEmail("student@example.test");
        Course course=new Course();course.setId(8);course.setTitle("Networks");
        Payment p=new Payment();p.setId(9);p.setOrderId("demo-paid");p.setPaymentId("txn-existing");p.setStatus("success");p.setStudent(student);p.setCourse(course);p.setAmount(new java.math.BigDecimal("100.00"));p.setCurrency("INR");
        when(payments.findByOrderIdForUpdate("demo-paid")).thenReturn(Optional.of(p));
        var previous=org.springframework.security.core.context.SecurityContextHolder.getContext();
        try{org.springframework.security.core.context.SecurityContextHolder.setContext(org.springframework.security.core.context.SecurityContextHolder.createEmptyContext());var result=service.simulatePaymentSuccess("demo-paid");assertEquals("demo-paid",result.getOrderId());assertEquals("success",result.getStatus());verify(payments,never()).save(any());}finally{org.springframework.security.core.context.SecurityContextHolder.setContext(previous);}
    }

}
