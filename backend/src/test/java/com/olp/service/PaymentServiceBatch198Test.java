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
class PaymentServiceBatch198Test {

    final PaymentService s=new PaymentService(mock(PaymentRepository.class),mock(CourseRepository.class),mock(EnrollmentRepository.class),mock(InstructorEarningRepository.class),mock(CouponService.class),mock(EmailService.class),mock(InvoiceService.class),mock(UserRepository.class));
    @Test void absentPaymentOrAuthenticationDoesNotCheckOwnership(){assertDoesNotThrow(()->s.assertPaymentOwnership(null,new Payment()));assertDoesNotThrow(()->s.assertPaymentOwnership(mock(Authentication.class),null));}
    @Test void ownerMayBeRecognizedByEmailWhenIdIsDifferent(){User principal=new User();principal.setId(196);principal.setEmail("STUDENT@example.test");principal.setRole("student");User owner=new User();owner.setId(197);owner.setEmail("student@example.test");Payment p=new Payment();p.setStudent(owner);Authentication a=mock(Authentication.class);when(a.getPrincipal()).thenReturn(principal);assertDoesNotThrow(()->s.assertPaymentOwnership(a,p));}
    @Test void adminPrincipalCanAccessAnyOrder(){User principal=new User();principal.setRole("admin");Authentication a=mock(Authentication.class);when(a.getPrincipal()).thenReturn(principal);assertDoesNotThrow(()->s.assertPaymentOwnership(a,new Payment()));}
    @Test void absentStudentEmailDoesNotTriggerNameComparison(){Payment p=new Payment();p.setStudent(new User());Authentication a=mock(Authentication.class);when(a.getName()).thenReturn("unknown");assertDoesNotThrow(()->s.assertPaymentOwnership(a,p));}

}
