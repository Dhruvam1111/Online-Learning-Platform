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
class InstructorPayoutServiceBatch153Test {

    final InstructorEarningRepository earnings=mock(InstructorEarningRepository.class);final InstructorPayoutService service=new InstructorPayoutService(earnings);
    User instructor(){User u=new User();u.setId(7);u.setRole("instructor");return u;}
    @Test void excessivePageIndexIsRejected(){assertThrows(IllegalArgumentException.class,()->service.earningsPage(instructor(),1000001,20));verifyNoInteractions(earnings);}
    @Test void excessivePageSizeIsRejected(){assertThrows(IllegalArgumentException.class,()->service.earningsPage(instructor(),0,201));verifyNoInteractions(earnings);}
    @Test void payoutQuoteSubtractsRefundDebtBeforeWithholding(){RoyaltyRefundService royalties=mock(RoyaltyRefundService.class);FinancialGovernanceService governance=mock(FinancialGovernanceService.class);org.springframework.test.util.ReflectionTestUtils.setField(service,"royalties",royalties);org.springframework.test.util.ReflectionTestUtils.setField(service,"governance",governance);InstructorEarningRepository.EarningsTotals totals=mock(InstructorEarningRepository.EarningsTotals.class);when(earnings.summarize(7)).thenReturn(totals);when(totals.getUnpaid()).thenReturn(new java.math.BigDecimal("100.00"));when(royalties.debt(7)).thenReturn(new java.math.BigDecimal("20.00"));when(governance.withholdingRate()).thenReturn(new java.math.BigDecimal("0.10"));Map<String,Object> quote=service.payoutQuote(instructor());assertEquals(new java.math.BigDecimal("8.00"),quote.get("withholdingAmount"));assertEquals(new java.math.BigDecimal("72.00"),quote.get("netPayout"));}

}
