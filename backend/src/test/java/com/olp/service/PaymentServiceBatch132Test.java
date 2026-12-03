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
class PaymentServiceBatch132Test {

    final PaymentRepository payments=mock(PaymentRepository.class);
    final PaymentService service=new PaymentService(payments,mock(CourseRepository.class),mock(EnrollmentRepository.class),mock(InstructorEarningRepository.class),mock(CouponService.class),mock(EmailService.class),mock(InvoiceService.class),mock(UserRepository.class));
    @Test void simulationCannotConfirmMissingOrder(){when(payments.findByOrderIdForUpdate("missing")).thenReturn(Optional.empty());assertEquals("Payment order not found: missing",assertThrows(ResourceNotFoundException.class,()->service.simulatePaymentSuccess("missing")).getMessage());verify(payments).findByOrderIdForUpdate("missing");}
    @Test void administratorAuthorityAllowsDifferentStudentOrder(){User owner=new User();owner.setId(1);Payment p=new Payment();p.setStudent(owner);var auth=new org.springframework.security.authentication.UsernamePasswordAuthenticationToken("admin@example.test","",List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_admin")));assertDoesNotThrow(()->service.assertPaymentOwnership(auth,p));}
    @Test void nonAdminAuthorityDoesNotAllowDifferentStudentOrder(){User owner=new User();owner.setId(1);owner.setEmail("owner@example.test");Payment p=new Payment();p.setStudent(owner);var auth=new org.springframework.security.authentication.UsernamePasswordAuthenticationToken("other@example.test","",List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_student")));assertThrows(org.springframework.security.access.AccessDeniedException.class,()->service.assertPaymentOwnership(auth,p));}

}
