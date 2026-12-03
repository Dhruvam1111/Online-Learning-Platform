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
class InstructorEarningsSummaryServiceBatch151Test {

    final PaymentPolicyService policies=mock(PaymentPolicyService.class);
    final FinancialGovernanceService governance=mock(FinancialGovernanceService.class);
    final InstructorEarningsSummaryService service=new InstructorEarningsSummaryService(null,null,null,null,policies,governance,null,null);
    Object accounting(Payment p,java.math.BigDecimal rate){when(policies.forOrder("order-151")).thenReturn(Map.of("commissionRate",new java.math.BigDecimal("0.20"),"taxRate",new java.math.BigDecimal("0.18"),"commissionTaxRate",new java.math.BigDecimal("0.18")));when(governance.commissionTaxRate()).thenReturn(new java.math.BigDecimal("0.18"));p.setOrderId("order-151");return org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"computeTransactionAccounting",p,rate);}
    Object field(Object a,String n){return org.springframework.test.util.ReflectionTestUtils.getField(a,n);}
    @Test void recordedRefundWithoutRefundedStatusReducesSales(){Payment p=new Payment();p.setAmount(new java.math.BigDecimal("100"));p.setWalletAmountUsed(java.math.BigDecimal.ZERO);p.setRefundStatus("none");p.setRefundAmount(new java.math.BigDecimal("30"));p.setPlatformFee(new java.math.BigDecimal("20"));Object a=accounting(p,new java.math.BigDecimal("0.10"));assertEquals(new java.math.BigDecimal("30.00"),field(a,"refunds"));assertEquals(true,field(a,"refunded"));assertEquals(new java.math.BigDecimal("50.40"),field(a,"netEarnings"));verify(policies).forOrder("order-151");}
    @Test void pendingRefundWithoutAmountReservesFullSale(){Payment p=new Payment();p.setAmount(new java.math.BigDecimal("100"));p.setWalletAmountUsed(java.math.BigDecimal.ZERO);p.setRefundStatus("pending");p.setRefundAmount(java.math.BigDecimal.ZERO);Object a=accounting(p,java.math.BigDecimal.ZERO);assertEquals(new java.math.BigDecimal("100.00"),field(a,"pendingRefunds"));assertEquals(new java.math.BigDecimal("0.00"),field(a,"refunds"));assertEquals(false,field(a,"refunded"));}
    @Test void refundAmountIsCappedAtSale(){Payment p=new Payment();p.setAmount(new java.math.BigDecimal("20"));p.setWalletAmountUsed(java.math.BigDecimal.ZERO);p.setRefundStatus("none");p.setRefundAmount(new java.math.BigDecimal("99"));Object a=accounting(p,java.math.BigDecimal.ZERO);assertEquals(new java.math.BigDecimal("20.00"),field(a,"refunds"));assertEquals(new java.math.BigDecimal("0.00"),field(a,"netEarnings"));}

}
