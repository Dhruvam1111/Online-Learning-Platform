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
class InstructorPayoutHistoryServiceBatch190Test {

    final InstructorPayoutHistoryService service=new InstructorPayoutHistoryService(mock(InstructorPayoutRepository.class),mock(InstructorEarningRepository.class),mock(WebhookEventRepository.class),mock(PaymentAuditService.class),mock(UserRepository.class));
    boolean match(PayoutHistoryItemDto item,String term){return Boolean.TRUE.equals(org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"matchesSearch",item,term));}
    boolean date(PayoutHistoryItemDto item,LocalDateTime start,LocalDateTime end){return Boolean.TRUE.equals(org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"matchesDateRange",item,start,end));}
    @Test void searchMatchesEachDistinctField(){PayoutHistoryItemDto item=new PayoutHistoryItemDto();item.setGatewayReference("REF-TEST");item.setBankName("Test Bank");item.setMaskedAccount("MASKED-1234");item.setStatusReason("Pending review");item.setHoldReason("Dispute hold");item.setInstructorName("Teacher");item.setCourseTitles(Arrays.asList(null,"Networks"));for(String term:List.of("ref-test","test bank","masked-1234","pending review","dispute hold","teacher","networks","")){assertTrue(match(item,term),term);}assertFalse(match(item,"unrelated"));item.setCourseTitles(null);assertFalse(match(item,"networks"));}
    @Test void dateRangeHandlesMissingDatesAndInclusiveBoundaries(){PayoutHistoryItemDto item=new PayoutHistoryItemDto();LocalDateTime now=LocalDateTime.of(2030,1,1,12,0);assertTrue(date(item,null,null));assertFalse(date(item,now,null));assertFalse(date(item,null,now));item.setPayoutDate(now);assertTrue(date(item,now,now));assertFalse(date(item,now.plusSeconds(1),null));assertFalse(date(item,null,now.minusSeconds(1)));assertTrue(date(item,null,now));assertTrue(date(item,now,null));}

}
