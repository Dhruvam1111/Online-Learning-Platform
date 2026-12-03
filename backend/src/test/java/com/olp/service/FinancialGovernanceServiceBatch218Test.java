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
class FinancialGovernanceServiceBatch218Test {

    final PaymentAuditService audit=mock(PaymentAuditService.class);final WalletRepository locks=mock(WalletRepository.class);final FinancialGovernanceService service=new FinancialGovernanceService(audit,locks);
    final java.math.BigDecimal zero=java.math.BigDecimal.ZERO, one=java.math.BigDecimal.ONE;
    User admin(){User u=new User();u.setId(218);u.setRole("admin");return u;}
    @Test void rejectsEveryInvalidRetentionAndWithholdingBoundary(){User u=admin();for(Integer v:Arrays.asList(null,2556,36501))assertThrows(IllegalArgumentException.class,()->service.update(u,v,365,zero,zero));for(Integer v:Arrays.asList(null,364,36501))assertThrows(IllegalArgumentException.class,()->service.update(u,2557,v,zero,zero));for(java.math.BigDecimal v:Arrays.asList(null,new java.math.BigDecimal("-0.01"),new java.math.BigDecimal("1.01"),new java.math.BigDecimal("0.12345")))assertThrows(IllegalArgumentException.class,()->service.update(u,2557,365,v,zero));verifyNoInteractions(locks,audit);}
    @Test void rejectsEveryInvalidCommissionTaxBoundary(){User u=admin();for(java.math.BigDecimal v:Arrays.asList(null,new java.math.BigDecimal("-0.01"),new java.math.BigDecimal("1.01"),new java.math.BigDecimal("0.12345")))assertThrows(IllegalArgumentException.class,()->service.update(u,2557,365,zero,v));verifyNoInteractions(locks,audit);}
    @Test void acceptsBothRetentionAndRateBoundaries(){User u=admin();var lower=service.update(u,2557,365,zero,zero);var upper=service.update(u,36500,36500,one,one);assertEquals(2557,lower.get("financialRetentionDays"));assertEquals(36500,upper.get("adminAuditRetentionDays"));assertEquals(one,upper.get("withholdingRate"));assertEquals(one,upper.get("commissionTaxRate"));verify(locks,times(2)).lockStudent(218);verify(audit,times(2)).record(startsWith("finance-policy-"),eq("finance.governance"),anyMap());}

}
