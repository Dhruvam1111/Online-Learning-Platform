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
class InstructorPayoutServiceBatch201Test {

    final InstructorEarningRepository earnings=mock(InstructorEarningRepository.class);final InstructorPayoutService s=new InstructorPayoutService(earnings);
    @Test void payoutEligibilityAcrossStatusesAndRefundStates(){Payment p=new Payment();p.setAmount(new java.math.BigDecimal("100"));p.setStatus("success");InstructorEarning e=new InstructorEarning();e.setPayment(p);for(String state:List.of("unpaid","processing","failed","delayed")){e.setPayoutStatus(state);assertEquals(Boolean.TRUE,org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"eligibleForPayout",e),state);}for(String state:List.of("paid","halted","disputed")){e.setPayoutStatus(state);assertEquals(Boolean.FALSE,org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"eligibleForPayout",e),state);}e.setPayoutStatus("unpaid");p.setRefundStatus("pending");assertEquals(Boolean.FALSE,org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"eligibleForPayout",e));p.setRefundStatus("refunded");p.setRefundAmount(new java.math.BigDecimal("10"));assertEquals(Boolean.TRUE,org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"eligibleForPayout",e));p.setRefundAmount(new java.math.BigDecimal("100"));assertEquals(Boolean.FALSE,org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"eligibleForPayout",e));}
    @Test void quoteRecoversOnlyAvailableDebt(){User u=new User();u.setId(196);u.setRole("instructor");var totals=mock(InstructorEarningRepository.EarningsTotals.class);when(totals.getUnpaid()).thenReturn(new java.math.BigDecimal("100"));when(earnings.summarize(196)).thenReturn(totals);var royalties=mock(RoyaltyRefundService.class);when(royalties.debt(196)).thenReturn(new java.math.BigDecimal("150"));org.springframework.test.util.ReflectionTestUtils.setField(s,"royalties",royalties);var quote=s.payoutQuote(u);assertEquals(new java.math.BigDecimal("100"),quote.get("refundDebtRecovered"));assertEquals(0,((java.math.BigDecimal)quote.get("netPayout")).signum());}

}
