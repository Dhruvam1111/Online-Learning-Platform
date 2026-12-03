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
class InstructorPayoutHistoryServiceBatch143Test {

    final InstructorPayoutRepository payouts=mock(InstructorPayoutRepository.class);final InstructorEarningRepository earnings=mock(InstructorEarningRepository.class);final InstructorPayoutHistoryService service=new InstructorPayoutHistoryService(payouts,earnings,mock(WebhookEventRepository.class),mock(PaymentAuditService.class),mock(UserRepository.class));
    InstructorPayout existing(String status){var payout=new InstructorPayout();payout.setStatus(status);payout.setEarningIdList(List.of(4));var earning=mock(InstructorEarning.class);when(earnings.findById(5)).thenReturn(Optional.of(earning));when(payouts.findByGatewayReferenceForUpdate("ref")).thenReturn(Optional.of(payout));return payout;}
    @Test void pendingWebhookCannotRegressSuccessfulPayout(){var payout=existing("successful");service.syncPayoutWebhookForEarning(null,5,"ref","payout.pending","event","Pending");assertEquals("successful",payout.getStatus());verify(payouts,never()).save(any());}
    @Test void successfulWebhookAddsEarningAndClearsOldReason(){var payout=existing("pending");payout.setStatusReason("Delayed previously");service.syncPayoutWebhookForEarning(null,5,"ref","payout.successful","event",null);assertEquals(List.of(4,5),payout.getEarningIdList());assertEquals("successful",payout.getStatus());assertNull(payout.getStatusReason());assertNotNull(payout.getSettledAt());assertEquals("event",payout.getLastWebhookEventId());verify(payouts).save(payout);}
    @Test void activeDisputePreservesHeldStatusOnFailedWebhook(){var payout=existing("held");payout.setDisputeActive(true);service.syncPayoutWebhookForEarning(null,5,"ref","payout.failed","event","  Bank refused  ");assertEquals("held",payout.getStatus());assertEquals("Bank refused",payout.getStatusReason());verify(payouts).save(payout);}

}
