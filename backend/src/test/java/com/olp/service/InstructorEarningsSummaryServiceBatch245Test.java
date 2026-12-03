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
class InstructorEarningsSummaryServiceBatch245Test {

    @Test void absentLegacyAccountingAmountsAreTreatedAsZero(){var s=new InstructorEarningsSummaryService(null,null,null,null,null,null,null,null);Payment p=mock(Payment.class);Object accounting=org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"computeTransactionAccounting",p,java.math.BigDecimal.ZERO);for(String field:List.of("sales","refunds","pendingRefunds","baseCommission","commissionTax","withholdingTax","totalTaxes","netEarnings","inclusiveSalesGst")){assertEquals(new java.math.BigDecimal("0.00"),org.springframework.test.util.ReflectionTestUtils.getField(accounting,field),field);}}
    @Test void legacyWalletOnlyPurchaseUsesCommissionDefault(){var s=new InstructorEarningsSummaryService(null,null,null,null,null,null,null,null);Payment p=mock(Payment.class);when(p.getWalletAmountUsed()).thenReturn(new java.math.BigDecimal("100"));Object accounting=org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"computeTransactionAccounting",p,null);assertEquals(new java.math.BigDecimal("100.00"),org.springframework.test.util.ReflectionTestUtils.getField(accounting,"sales"));assertEquals(new java.math.BigDecimal("80.00"),org.springframework.test.util.ReflectionTestUtils.getField(accounting,"netEarnings"));assertEquals(new java.math.BigDecimal("0.00"),org.springframework.test.util.ReflectionTestUtils.getField(accounting,"withholdingTax"));}

}
