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
class InstructorPayoutHistoryServiceBatch173Test {

    final InstructorPayoutRepository payouts = mock(InstructorPayoutRepository.class);
    final InstructorEarningRepository earnings = mock(InstructorEarningRepository.class);
    final InstructorPayoutHistoryService service = new InstructorPayoutHistoryService(payouts, earnings, mock(WebhookEventRepository.class), mock(PaymentAuditService.class), mock(UserRepository.class));
    final InstructorEarning earning = new InstructorEarning();
    final InstructorPayout payout = new InstructorPayout();
    User instructor(){User u=new User();u.setId(71);u.setRole("instructor");return u;}
    void setup(){earning.setId(72);earning.setInstructor(instructor());earning.setPayoutStatus("unpaid");payout.setEarningIdList(List.of(72));payout.setStatus("pending");when(payouts.findByInstructorIdOrderByPayoutDateDesc(71)).thenReturn(List.of(payout));}
    @Test void absentEarningOrInstructorCannotChangePayouts(){service.applyAdminHoldState(null,true,"hold");service.applyAdminHoldState(new InstructorEarning(),true,"hold");verifyNoInteractions(payouts);}
    @Test void administrativeHoldUsesDefaultReasonAndRemembersStatus(){setup();service.applyAdminHoldState(earning,true," ");assertEquals("held",payout.getStatus());assertEquals("pending",payout.getPreHoldStatus());assertEquals("Payout held pending administrative dispute review",payout.getDisputeReason());verify(payouts).save(payout);}
    @Test void releaseWithoutPreviousStatusFallsBackToPending(){setup();payout.setStatus("held");payout.setDisputeActive(true);when(earnings.findAllById(List.of(72))).thenReturn(List.of(earning));service.applyAdminHoldState(earning,false," ");assertEquals("pending",payout.getStatus());assertFalse(payout.getDisputeActive());assertNull(payout.getDisputeReason());verify(payouts).save(payout);}
    @Test void differentInstructorCannotReadExistingPayout(){User u=instructor();when(payouts.findByGatewayReference("other")).thenReturn(Optional.of(payout));assertEquals("You do not have access to this payout record.",assertThrows(org.springframework.security.access.AccessDeniedException.class,()->service.getPayoutDetail(u,"other")).getMessage());}

}
