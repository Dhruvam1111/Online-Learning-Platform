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
class InstructorPayoutHistoryServiceBatch197Test {

    final InstructorPayoutRepository payouts=mock(InstructorPayoutRepository.class);final InstructorEarningRepository earnings=mock(InstructorEarningRepository.class);final InstructorPayoutHistoryService s=new InstructorPayoutHistoryService(payouts,earnings,mock(WebhookEventRepository.class),mock(PaymentAuditService.class),mock(UserRepository.class));
    @Test void nullOrUnlinkedPaymentDisputeIsNoOp(){s.applyDisputeState(null,true,null,null,null);Payment p=new Payment();p.setId(196);s.applyDisputeState(p,true,null,null,null);verify(earnings).findByPaymentId(196);verifyNoInteractions(payouts);}
    @Test void unrelatedPayoutIsNotModifiedByHold(){User u=new User();u.setId(196);InstructorEarning e=new InstructorEarning();e.setId(197);e.setInstructor(u);InstructorPayout p=new InstructorPayout();when(payouts.findByInstructorIdOrderByPayoutDateDesc(196)).thenReturn(List.of(p));s.applyAdminHoldState(e,true,"review");verify(payouts,never()).save(any());}
    @Test void missingInstructorCannotResolvePayout(){InstructorEarning e=new InstructorEarning();assertNull(org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"findPayoutForEarning",e,"missing"));verify(payouts).findByGatewayReferenceForUpdate("missing");}
    @Test void storedAndLiveDisputeReasonsAreRetained(){InstructorEarning e=new InstructorEarning();e.setId(197);e.setPayoutStatus("disputed");Payment p=new Payment();p.setOrderId("order-196");e.setPayment(p);Object stored=org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"evaluateLiveDisputeOverlay",true,"Manual review",List.of(),Map.of(),Map.of());assertEquals("Manual review",org.springframework.test.util.ReflectionTestUtils.invokeMethod(stored,"reason"));Object live=org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"evaluateLiveDisputeOverlay",false,null,List.of(197),Map.of(197,e),Map.of());assertEquals("Active payment dispute on order order-196",org.springframework.test.util.ReflectionTestUtils.invokeMethod(live,"reason"));e.setPayoutStatus("halted");Object held=org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"evaluateLiveDisputeOverlay",false,null,List.of(197),Map.of(197,e),Map.of());assertEquals("Payout held pending dispute or policy review",org.springframework.test.util.ReflectionTestUtils.invokeMethod(held,"reason"));}
    @Test void unpaidBalanceIsRoundedInSummary(){var totals=mock(InstructorEarningRepository.EarningsTotals.class);when(totals.getUnpaid()).thenReturn(new java.math.BigDecimal("12.345"));when(earnings.summarize(196)).thenReturn(totals);PayoutStatusSummaryDto summary=org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"computeSummary",List.of(),196);assertEquals(new java.math.BigDecimal("12.35"),summary.getAvailableUnpaidBalance());}

}
