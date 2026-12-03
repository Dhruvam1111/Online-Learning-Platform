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
class PaymentServiceBatch139Test {

    final PaymentRepository payments=mock(PaymentRepository.class);
    final PaymentService service=new PaymentService(payments,mock(CourseRepository.class),mock(EnrollmentRepository.class),mock(InstructorEarningRepository.class),mock(CouponService.class),mock(EmailService.class),mock(InvoiceService.class),mock(UserRepository.class));
    @Test void simulatedPaymentDoesNotCreateMissingOrder(){when(payments.findByOrderIdForUpdate("missing")).thenReturn(Optional.empty());assertEquals("Payment order not found: missing",assertThrows(ResourceNotFoundException.class,()->service.simulatePaymentSuccess("missing")).getMessage());verify(payments).findByOrderIdForUpdate("missing");verify(payments,never()).save(any());}

}
