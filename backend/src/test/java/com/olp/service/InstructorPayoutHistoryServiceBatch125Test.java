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
class InstructorPayoutHistoryServiceBatch125Test {

    final InstructorPayoutHistoryService service=new InstructorPayoutHistoryService(mock(InstructorPayoutRepository.class),mock(InstructorEarningRepository.class),mock(WebhookEventRepository.class),mock(PaymentAuditService.class),mock(UserRepository.class));
    String detail(String type,String payload){return org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"extractTimelineDetail",type,payload);}
    @Test void defaultTimelineDescriptions(){Map<String,String> expected=Map.of("payout.settled","Payout transfer initiated and settled","payout.pending","Gateway processing payout transfer","payout.processing","Gateway processing payout transfer","payout.successful","Gateway confirmed payout settlement","payout.delayed","Gateway reported payout delay","payout.hold","Payout placed on hold","payout.release","Payout hold released","chargeback.opened","Payment dispute opened — payout held (DR-PY09)","unknown.event","unknown.event");expected.forEach((type,message)->assertEquals(message,detail(type,"{}"),type));}
    @Test void invalidPayloadFallsBackToEventDescription(){assertEquals("Gateway reported payout delay",detail("payout.delayed","not-json"));assertEquals("Payout hold released",detail("payout.release"," "));assertEquals("Payout placed on hold",detail("payout.hold",null));}
    @Test void explicitReasonAndResolution(){assertEquals("Bank review",detail("payout.hold","{\"reason\":\"Bank review\"}"));assertEquals("Chargeback resolved (unknown)",detail("chargeback.resolved","{}"));assertEquals("Chargeback resolved (lost)",detail("chargeback.resolved","{\"outcome\":\"lost\"}"));}
    @Test void canonicalEarningStatuses(){assertEquals("delayed",InstructorPayoutHistoryService.mapCanonicalToEarningStatus("delayed"));assertEquals("halted",InstructorPayoutHistoryService.mapCanonicalToEarningStatus("held"));assertEquals("processing",InstructorPayoutHistoryService.mapCanonicalToEarningStatus("pending"));}
    @Test void isoTimestampIsPreserved(){assertEquals(LocalDateTime.of(2026,1,3,12,45),org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"parseStartDate","2026-01-03T12:45:00"));}

}
