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
class InstructorPayoutServiceBatch208Test {

    final InstructorEarningRepository earnings=mock(InstructorEarningRepository.class);final InstructorPayoutHistoryService history=mock(InstructorPayoutHistoryService.class);final PaymentAuditService audit=mock(PaymentAuditService.class);final InstructorPayoutService service=new InstructorPayoutService(earnings);{org.springframework.test.util.ReflectionTestUtils.setField(service,"payoutHistoryService",history);}
    @Test void holdAndReleasePersistAuditAndHistory(){User admin=new User();admin.setId(208);admin.setRole("admin");Payment p=new Payment();p.setStatus("success");p.setRefundStatus("none");p.setAmount(java.math.BigDecimal.TEN);InstructorEarning e=new InstructorEarning();e.setPayment(p);e.setPayoutStatus("unpaid");when(earnings.findById(209)).thenReturn(Optional.of(e));org.springframework.test.util.ReflectionTestUtils.setField(service,"audit",audit);service.haltEarningPayout(admin,209,"Dispute under review");assertEquals("halted",e.getPayoutStatus());verify(history).applyAdminHoldState(e,true,"Dispute under review");verify(audit).record(startsWith("hold-"),eq("payout.hold"),anyMap());service.unhaltEarningPayout(admin,209,"Dispute resolved");assertEquals("unpaid",e.getPayoutStatus());verify(history).applyAdminHoldState(e,false,"Dispute resolved");verify(audit).record(startsWith("release-"),eq("payout.release"),anyMap());verify(earnings,times(2)).save(e);}
    @Test void pendingRefundPreventsRelease(){User admin=new User();admin.setId(208);admin.setRole("admin");Payment p=new Payment();p.setStatus("success");p.setRefundStatus("pending");InstructorEarning e=new InstructorEarning();e.setPayment(p);e.setPayoutStatus("halted");when(earnings.findById(209)).thenReturn(Optional.of(e));assertThrows(IllegalStateException.class,()->service.unhaltEarningPayout(admin,209,"Dispute resolved"));assertEquals("halted",e.getPayoutStatus());verify(earnings,never()).save(any());}

}
