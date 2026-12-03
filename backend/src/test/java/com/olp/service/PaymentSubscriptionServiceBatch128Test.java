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
class PaymentSubscriptionServiceBatch128Test {

    final PaymentAuditService audit=mock(PaymentAuditService.class);
    final WalletRepository locks=mock(WalletRepository.class);
    final SimulatedPaymentMethods methods=mock(SimulatedPaymentMethods.class);
    final PaymentService payments=mock(PaymentService.class);
    final CourseRepository courses=mock(CourseRepository.class);
    final PaymentSubscriptionService service=new PaymentSubscriptionService(audit,locks,methods,payments,courses,mock(PaymentPolicyService.class));
    User student(){User u=new User();u.setId(7);u.setRole("student");return u;}
    @Test void simpleCreateRequiresConsent(){assertEquals("Explicit subscription consent is required.",assertThrows(IllegalArgumentException.class,()->service.create(student(),9,"token",false)).getMessage());verify(locks).lockStudent(7);verifyNoInteractions(methods,payments,courses);}
    @Test void simpleCreateRequiresSavedMethod(){User u=student();when(methods.list(u)).thenReturn(List.of());assertEquals("Choose an active saved method.",assertThrows(IllegalArgumentException.class,()->service.create(u,9,"token",true)).getMessage());verifyNoInteractions(payments,courses);}

}
