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
class InstructorPayoutHistoryServiceBatch159Test {

    final InstructorPayoutRepository payouts=mock(InstructorPayoutRepository.class);
    final InstructorEarningRepository earnings=mock(InstructorEarningRepository.class);
    final InstructorPayoutHistoryService service=new InstructorPayoutHistoryService(payouts,earnings,mock(WebhookEventRepository.class),mock(PaymentAuditService.class),mock(UserRepository.class));
    final Payment payment=new Payment();final InstructorEarning earning=new InstructorEarning();final InstructorPayout payout=new InstructorPayout();
    void setup(String previous){User u=new User();u.setId(7);payment.setId(9);payment.setOrderId("order-nine");payment.setStatus("success");earning.setId(4);earning.setInstructor(u);earning.setPayment(payment);earning.setPayoutStatus("unpaid");payout.setEarningIdList(List.of(4));payout.setStatus("held");payout.setPreHoldStatus(previous);payout.setDisputeActive(true);when(earnings.findByPaymentId(9)).thenReturn(List.of(earning));when(payouts.findByInstructorIdOrderByPayoutDateDesc(7)).thenReturn(List.of(payout));when(earnings.findAllById(List.of(4))).thenReturn(List.of(earning));}
    @Test void disputeLossAfterSettlementRecordsChargeback(){setup("successful");service.applyDisputeState(payment,false,"lost","e1",null);assertEquals("successful",payout.getStatus());assertEquals("Dispute lost — chargeback adjustment recorded",payout.getStatusReason());assertFalse(payout.getDisputeActive());assertNull(payout.getPreHoldStatus());verify(payouts).save(payout);}
    @Test void disputeLossBeforeSettlementReversesPayout(){setup("pending");service.applyDisputeState(payment,false,"lost","e2",null);assertEquals("failed",payout.getStatus());assertEquals("Dispute lost — payout reversed",payout.getStatusReason());assertFalse(payout.getDisputeActive());verify(payouts).save(payout);}
    @Test void unresolvedLinkedEarningKeepsPayoutHeld(){setup("pending");earning.setPayoutStatus("halted");service.applyDisputeState(payment,false,"won","e3",null);assertEquals("held",payout.getStatus());assertTrue(payout.getDisputeActive());assertEquals("e3",payout.getLastWebhookEventId());verify(payouts).save(payout);}
    @Test void missingDisputeReasonUsesOrderReference(){setup("pending");service.applyDisputeState(payment,true,null,"e4"," ");assertEquals("Active payment dispute on order order-nine",payout.getDisputeReason());assertEquals("held",payout.getStatus());verify(payouts).save(payout);}
    @Test void unrelatedPayoutIsNotChanged(){setup("pending");payout.setEarningIdList(List.of(99));service.applyDisputeState(payment,true,null,"e5",null);verify(payouts,never()).save(any());}

}
