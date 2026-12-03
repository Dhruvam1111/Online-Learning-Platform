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
class ExceptionalRefundServiceBatch128Test {

    final PaymentRepository payments=mock(PaymentRepository.class);
    final PaymentAuditService audit=mock(PaymentAuditService.class);
    final RefundService settlement=mock(RefundService.class);
    final ExceptionalRefundService service=new ExceptionalRefundService(payments,mock(RefundRepository.class),audit,settlement);
    User admin(){User u=new User();u.setId(7);u.setRole("admin");return u;}
    @Test void refundRequiresExistingOrder(){when(payments.findByPaymentIdForUpdate("missing")).thenReturn(Optional.empty());when(payments.findByOrderIdForUpdate("missing")).thenReturn(Optional.empty());assertEquals("Order not found.",assertThrows(IllegalArgumentException.class,()->service.submit(admin(),new RefundRequest("missing",java.math.BigDecimal.ONE,"Reason"))).getMessage());verifyNoInteractions(audit,settlement);}
    @Test void refundDecisionRequiresExistingOrder(){when(audit.get("exception-missing")).thenReturn(Map.of("orderId","missing"));when(payments.findByOrderIdForUpdate("missing")).thenReturn(Optional.empty());assertEquals("Order not found.",assertThrows(IllegalArgumentException.class,()->service.decide(admin(),"exception-missing","rejected","Reason")).getMessage());verifyNoInteractions(settlement);}

}
