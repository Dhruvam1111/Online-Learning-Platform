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
class PaymentPolicyServiceBatch220Test {

    final PaymentAuditService audit=mock(PaymentAuditService.class); final PaymentPolicyService service=new PaymentPolicyService(audit,mock(WalletRepository.class));
    @Test void governanceOverridesCommissionTax(){FinancialGovernanceService governance=mock(FinancialGovernanceService.class);when(governance.commissionTaxRate()).thenReturn(new java.math.BigDecimal("0.12"));org.springframework.test.util.ReflectionTestUtils.setField(service,"governance",governance);assertEquals(new java.math.BigDecimal("0.12"),service.current().get("commissionTaxRate"));}
    @Test void historicalOrderUsesStoredPolicy(){Map<String,Object> snapshot=Map.of("commissionRate",new java.math.BigDecimal("0.11"),"taxRate",new java.math.BigDecimal("0.09"));when(audit.exists("policy-order-220")).thenReturn(true);when(audit.get("policy-order-220")).thenReturn(snapshot);assertEquals(snapshot,service.forOrder("220"));}
    @Test void unsavedCourseAndCatalogPricing(){Course c=new Course();c.setPrice(java.math.BigDecimal.TEN);assertEquals(java.math.BigDecimal.TEN,service.price(c));c.setPrice(new java.math.BigDecimal("-1"));c.setTitle("Java backend");assertEquals(new java.math.BigDecimal("799"),service.price(c));org.springframework.test.util.ReflectionTestUtils.setField(c,"price",null);c.setTitle("Database");assertEquals(new java.math.BigDecimal("699"),service.price(c));}

}
