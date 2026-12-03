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
class PaymentServiceBatch148Test {

    final PaymentRepository payments=mock(PaymentRepository.class);
    final PaymentService service=new PaymentService(payments,mock(CourseRepository.class),mock(EnrollmentRepository.class),mock(InstructorEarningRepository.class),mock(CouponService.class),mock(EmailService.class),mock(InvoiceService.class),mock(UserRepository.class));
    @Test void simulatedConfirmationRejectsUnknownOrder(){when(payments.findByOrderIdForUpdate("missing-demo")).thenReturn(Optional.empty());assertEquals("Payment order not found: missing-demo",assertThrows(ResourceNotFoundException.class,()->service.simulatePaymentSuccess("missing-demo")).getMessage());verify(payments).findByOrderIdForUpdate("missing-demo");verify(payments,never()).save(any());}
    @Test void simulatedConfirmationCannotReviveFailedOrder(){Payment p=new Payment();p.setStatus("failed");when(payments.findByOrderIdForUpdate("failed-demo")).thenReturn(Optional.of(p));var previous=org.springframework.security.core.context.SecurityContextHolder.getContext();try{org.springframework.security.core.context.SecurityContextHolder.setContext(org.springframework.security.core.context.SecurityContextHolder.createEmptyContext());assertEquals("Payment order failed-demo has already failed and cannot be confirmed.",assertThrows(IllegalStateException.class,()->service.simulatePaymentSuccess("failed-demo")).getMessage());verify(payments,never()).save(any());}finally{org.springframework.security.core.context.SecurityContextHolder.setContext(previous);}}

}
