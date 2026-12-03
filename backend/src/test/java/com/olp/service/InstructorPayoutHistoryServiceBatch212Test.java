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
class InstructorPayoutHistoryServiceBatch212Test {

    final InstructorEarningRepository earnings=mock(InstructorEarningRepository.class);final PaymentAuditService audit=mock(PaymentAuditService.class);final InstructorPayoutHistoryService service=new InstructorPayoutHistoryService(mock(InstructorPayoutRepository.class),earnings,mock(WebhookEventRepository.class),audit,mock(UserRepository.class));
    @Test void otherInstructorLegacySettlementIsExcluded(){when(audit.list("payout.settled")).thenReturn(List.of(Map.of("instructorId",999,"reference","other","amount","90")));List<PayoutHistoryItemDto> items=org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"buildReconciledPayoutItems",212);assertTrue(items.isEmpty());verify(earnings).findByInstructorIdOrderByCreatedAtDesc(212);}
    @Test void legacyReferencePreventsDuplicatedLivePayout(){InstructorEarning e=new InstructorEarning();e.setId(213);e.setPayoutStatus("paid");Payment p=new Payment();p.setOrderId("order212");e.setPayment(p);when(earnings.findByInstructorIdOrderByCreatedAtDesc(212)).thenReturn(List.of(e));when(audit.list("payout.settled")).thenReturn(List.of(Map.of("instructorId",212,"reference","PAYOUT-order212-E213","amount","90","status","paid")));List<PayoutHistoryItemDto> items=org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"buildReconciledPayoutItems",212);assertEquals(1,items.size());assertEquals("PAYOUT-order212-E213",items.get(0).getGatewayReference());assertEquals(new java.math.BigDecimal("90.00"),items.get(0).getAmount());}

}
