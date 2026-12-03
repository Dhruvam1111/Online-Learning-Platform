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
class InstructorPayoutHistoryServiceBatch182Test {

    final InstructorPayoutRepository payouts=mock(InstructorPayoutRepository.class);final PaymentAuditService audit=mock(PaymentAuditService.class);final InstructorPayoutHistoryService service=new InstructorPayoutHistoryService(payouts,mock(InstructorEarningRepository.class),mock(WebhookEventRepository.class),audit,mock(UserRepository.class));
    @Test void validHoldReasonsAreRetainedAndInvalidRowsIgnored(){when(audit.list("payout.hold")).thenReturn(List.of(Map.of("earningId",81,"reason","Review required"),Map.of("earningId","82","reason","Bank dispute"),Map.of("earningId","invalid","reason","Ignore"),Map.of("earningId",83,"reason"," "),Map.of("earningId",84)));Map<Integer,String> result=org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"loadLatestAdminHoldReasons");assertEquals(Map.of(81,"Review required",82,"Bank dispute"),result);}
    @Test void payoutLookupSkipsUnrelatedRowsAndFindsMatchingEarning(){User u=new User();u.setId(81);InstructorEarning e=new InstructorEarning();e.setId(82);e.setInstructor(u);InstructorPayout first=new InstructorPayout();first.setEarningIdList(List.of(99));InstructorPayout second=new InstructorPayout();second.setEarningIdList(List.of(82));when(payouts.findByInstructorIdOrderByPayoutDateDesc(81)).thenReturn(List.of(first,second));assertSame(second,org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"findPayoutForEarning",e," "));}
    @Test void disputeCheckSkipsNullAndRecognizesDisputedPayment(){InstructorEarning e=new InstructorEarning();e.setPayoutStatus("unpaid");Payment p=new Payment();p.setStatus("disputed");e.setPayment(p);Boolean held=org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"hasActiveDisputeOrHold",Arrays.asList(null,e));assertEquals(Boolean.TRUE,held);}

}
