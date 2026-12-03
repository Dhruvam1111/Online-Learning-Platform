package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.service.*;
import com.olp.exception.*;
import com.olp.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.context.ApplicationEventPublisher;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class InstructorPayoutServiceBatch105Test {

    final InstructorEarningRepository earnings=mock(InstructorEarningRepository.class);
    final InstructorPayoutHistoryService history=mock(InstructorPayoutHistoryService.class);
    final InstructorPayoutService service=new InstructorPayoutService(earnings);{org.springframework.test.util.ReflectionTestUtils.setField(service,"payoutHistoryService",history);org.springframework.test.util.ReflectionTestUtils.setField(service,"payoutAccountService",mock(InstructorPayoutAccountService.class));}
    User user(int id,String role){User u=new User();u.setId(id);u.setRole(role);return u;}
    @Test void releasingHeldPayoutLocksAndRefreshesPayment(){jakarta.persistence.EntityManager em=mock(jakarta.persistence.EntityManager.class);ReflectionTestUtils.setField(service,"entityManager",em);Payment p=new Payment();p.setId(7);p.setStatus("success");InstructorEarning e=new InstructorEarning();e.setPayment(p);e.setPayoutStatus("halted");when(earnings.findById(3)).thenReturn(Optional.of(e));service.unhaltEarningPayout(user(1,"admin"),3);assertEquals("unpaid",e.getPayoutStatus());verify(em).find(Payment.class,7,jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);verify(em).refresh(e);verify(em).refresh(p);verify(earnings).save(e);verify(history).applyAdminHoldState(eq(e),eq(false),anyString());}
    @Test void auditHistoryFiltersByInstructorButNotAdmin(){PaymentAuditService audit=mock(PaymentAuditService.class);ReflectionTestUtils.setField(service,"audit",audit);Map<String,Object> first=Map.of("instructorId",1);Map<String,Object> second=Map.of("instructorId",2);when(audit.list("payout.settled")).thenReturn(List.of(first,second));assertEquals(List.of(first),service.payoutHistory(user(1,"instructor")));assertEquals(List.of(first,second),service.payoutHistory(user(3,"admin")));assertThrows(AccessDeniedException.class,()->service.payoutHistory(user(1,"student")));}
    @Test void refundPendingPreventsHeldPayoutRelease(){Payment p=new Payment();p.setStatus("success");p.setRefundStatus("pending");InstructorEarning e=new InstructorEarning();e.setPayment(p);e.setPayoutStatus("halted");when(earnings.findById(3)).thenReturn(Optional.of(e));assertThrows(IllegalStateException.class,()->service.unhaltEarningPayout(user(1,"admin"),3,"Review completed"));verify(earnings,never()).save(any());assertEquals("halted",e.getPayoutStatus());}

}
