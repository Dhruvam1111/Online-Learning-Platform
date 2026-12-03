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
class PaymentPolicyServiceBatch122Test {

    @Test void orderSnapshotPersistsCurrentDefaultPolicy(){PaymentAuditService audit=mock(PaymentAuditService.class);WalletRepository wallets=mock(WalletRepository.class);when(audit.list("financial.policy")).thenReturn(List.of());PaymentPolicyService service=new PaymentPolicyService(audit,wallets);service.snapshot("order-123");verify(audit).record("policy-order-order-123","order.policy",Map.of("commissionRate",new java.math.BigDecimal("0.20"),"taxRate",new java.math.BigDecimal("0.18"),"defaultPrice",new java.math.BigDecimal("499.00"),"commissionTaxRate",new java.math.BigDecimal("0.18")));verifyNoInteractions(wallets);}

}
