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
class InstructorPayoutHistoryServiceBatch191Test {

    final InstructorEarningRepository earnings=mock(InstructorEarningRepository.class);final WebhookEventRepository events=mock(WebhookEventRepository.class);final UserRepository users=mock(UserRepository.class);
    final InstructorPayoutHistoryService service=new InstructorPayoutHistoryService(mock(InstructorPayoutRepository.class),earnings,events,mock(PaymentAuditService.class),users);
    WebhookEvent event(String id,String type,String payload,int day){WebhookEvent e=new WebhookEvent(id,type,payload);e.setProcessedAt(LocalDateTime.of(2026,1,day,0,0));return e;}
    @Test void timelineMatchesMultipleReferenceFormsAndSortsEvents(){PayoutHistoryItemDto item=new PayoutHistoryItemDto();item.setEarningIds(List.of(191));item.setGatewayReference("ref-191");InstructorEarning earning=new InstructorEarning();earning.setId(191);Payment p=new Payment();p.setOrderId("order-191");earning.setPayment(p);when(earnings.findAllById(any())).thenReturn(List.of(earning));when(events.findByEventTypeInOrderByProcessedAtDesc(any())).thenReturn(List.of(event("other","payout.failed","{\"earningId\":999}",7),event("broken","payout.failed","not json",6),event("order","chargeback.resolved","{\"orderId\":\"order-191\",\"outcome\":\"won\"}",5),event("array","payout.release","{\"earningIds\":[\"bad\",999,191]}",4),event("camel","payout.hold","{\"earningId\":191,\"reason\":\"Review\"}",3),event("snake","payout.processing","{\"earning_id\":191}",2),event("ref-191","payout.settled",null,1)));List<PayoutStatusTimelineEventDto> result=org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"buildTimeline",item);assertEquals(List.of("ref-191","snake","camel","array","order"),result.stream().map(PayoutStatusTimelineEventDto::getEventId).toList());assertEquals(List.of("successful","pending","held","pending","successful"),result.stream().map(PayoutStatusTimelineEventDto::getMappedStatus).toList());assertEquals("Review",result.get(2).getDetail());}
    @Test void timelineMatchesPayloadReferenceAndUnsuccessfulDispute(){PayoutHistoryItemDto item=new PayoutHistoryItemDto();item.setGatewayReference("ref-191");when(events.findByEventTypeInOrderByProcessedAtDesc(any())).thenReturn(List.of(event("a","chargeback.resolved","{\"gateway_reference\":\"REF-191\",\"outcome\":\"lost\"}",1),event("b","payout.delayed","{\"payout_reference\":\"ref-191\"}",2),event("c","payout.failed"," ",3)));List<PayoutStatusTimelineEventDto> result=org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"buildTimeline",item);assertEquals(List.of("failed","delayed"),result.stream().map(PayoutStatusTimelineEventDto::getMappedStatus).toList());assertEquals("Chargeback resolved (lost)",result.get(0).getDetail());verifyNoInteractions(earnings);}
    @Test void administratorScopeAndDisplayName(){User admin=new User();admin.setId(1);admin.setRole("admin");User instructor=new User();instructor.setName("Test Instructor");when(users.findById(191)).thenReturn(Optional.of(instructor));assertEquals(Integer.valueOf(191),org.springframework.test.util.ReflectionTestUtils.<Integer>invokeMethod(service,"resolveScopedInstructorId",admin,191));assertEquals("All Instructors",org.springframework.test.util.ReflectionTestUtils.<String>invokeMethod(service,"resolveScopeDisplayName",admin,null));assertEquals("Test Instructor",org.springframework.test.util.ReflectionTestUtils.<String>invokeMethod(service,"resolveScopeDisplayName",admin,191));assertEquals("Instructor #999",org.springframework.test.util.ReflectionTestUtils.<String>invokeMethod(service,"resolveScopeDisplayName",admin,999));}
    @Test void courseTitlesAreUniqueAndInstructorNameComesFromEarning(){InstructorEarning a=new InstructorEarning(),b=new InstructorEarning();User u=new User();u.setName("Instructor");a.setInstructor(u);Course c=new Course();c.setTitle("Networks");a.setCourse(c);b.setCourse(c);Map<Integer,InstructorEarning> rows=Map.of(1,a,2,b);assertEquals(List.of("Networks"),org.springframework.test.util.ReflectionTestUtils.<List<String>>invokeMethod(service,"extractCourseTitles",List.of(99,1,2),rows));assertEquals("Instructor",org.springframework.test.util.ReflectionTestUtils.<String>invokeMethod(service,"resolveInstructorName",191,List.of(99,1),rows));verifyNoInteractions(users);}

}
