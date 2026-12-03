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
class InstructorPayoutServiceBatch251Test {

    @Test void outstandingRefundDebtCannotExceedGrossRoyaltyInQuote(){
        var earnings=mock(InstructorEarningRepository.class);var service=new InstructorPayoutService(earnings);var totals=mock(InstructorEarningRepository.EarningsTotals.class);var royalties=mock(RoyaltyRefundService.class);var governance=mock(FinancialGovernanceService.class);
        User instructor=new User();instructor.setId(251);instructor.setRole("instructor");when(earnings.summarize(251)).thenReturn(totals);when(totals.getUnpaid()).thenReturn(new java.math.BigDecimal("50.00"));when(royalties.debt(251)).thenReturn(new java.math.BigDecimal("100.00"));when(governance.withholdingRate()).thenReturn(new java.math.BigDecimal("0.10"));
        org.springframework.test.util.ReflectionTestUtils.setField(service,"royalties",royalties);org.springframework.test.util.ReflectionTestUtils.setField(service,"governance",governance);
        var quote=service.payoutQuote(instructor);assertEquals(new java.math.BigDecimal("50.00"),quote.get("refundDebtRecovered"));assertEquals(new java.math.BigDecimal("100.00"),quote.get("outstandingRefundDebt"));assertEquals(new java.math.BigDecimal("0.00"),quote.get("withholdingAmount"));assertEquals(new java.math.BigDecimal("0.00"),quote.get("netPayout"));
    }

}
