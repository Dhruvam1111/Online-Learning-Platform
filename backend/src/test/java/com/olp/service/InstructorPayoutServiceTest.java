package com.olp.service;

import com.olp.dto.BankPayoutRequest;
import com.olp.entity.*;
import com.olp.exception.ResourceNotFoundException;
import com.olp.repository.InstructorEarningRepository;
import org.junit.jupiter.api.*;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class InstructorPayoutServiceTest {
    InstructorEarningRepository repo = mock(InstructorEarningRepository.class);
    InstructorPayoutHistoryService history = mock(InstructorPayoutHistoryService.class);
    PaymentAuditService audit = mock(PaymentAuditService.class);
    InstructorPayoutService service = new InstructorPayoutService(repo);
    User teacher = new User("Teacher","t@example.com","hash","instructor","active");
    User admin = new User("Admin","a@example.com","hash","admin","active");
    User student = new User("Student","s@example.com","hash","student","active");
    BankPayoutRequest bank = new BankPayoutRequest("1234567890","HDFC0001234","HDFC Bank");
    @BeforeEach void setup() { teacher.setId(1); admin.setId(2); student.setId(3); ReflectionTestUtils.setField(service,"audit",audit); ReflectionTestUtils.setField(service,"payoutHistoryService",history); }
    InstructorEarning earning(int id,String status,String paymentStatus,String refundStatus) {
        Course course=new Course(); course.setId(10); course.setTitle("Networks");
        Payment payment=new Payment(); payment.setOrderId("order-"+id); payment.setStatus(paymentStatus); payment.setRefundStatus(refundStatus); payment.setAmount(BigDecimal.valueOf(100));
        InstructorEarning e=new InstructorEarning(); e.setId(id); e.setInstructor(teacher); e.setCourse(course); e.setPayment(payment); e.setGrossAmount(BigDecimal.valueOf(100)); e.setPlatformCommission(BigDecimal.valueOf(20)); e.setNetInstructorEarning(BigDecimal.valueOf(80)); e.setPayoutStatus(status); return e;
    }
    @Test void reportSeparatesUnpaidEligibleEarnings() {
        var rows=List.of(earning(1,"unpaid","success",null),earning(2,"paid","success",null),earning(3,"unpaid","success","pending"),earning(4,"unpaid","failed",null));
        when(repo.findByInstructorIdOrderByCreatedAtDesc(1)).thenReturn(rows);
        var result=service.getEarningsReport(teacher); assertEquals(0,BigDecimal.valueOf(400).compareTo(result.getLifetimeGrossRevenue())); assertEquals(0,BigDecimal.valueOf(80).compareTo(result.getUnpaidBalance())); assertEquals(4,result.getSales().size());
        when(repo.findAll()).thenReturn(rows); assertEquals(4,service.getEarningsReport(admin).getSales().size()); assertEquals(4,service.getAllEarningsForAdmin(admin).size());
    }
    @Test void accessControl() {
        assertThrows(AccessDeniedException.class,()->service.getEarningsReport(null)); assertThrows(AccessDeniedException.class,()->service.getEarningsReport(student));
        assertThrows(AccessDeniedException.class,()->service.getAllEarningsForAdmin(teacher)); assertThrows(AccessDeniedException.class,()->service.settleEarningPayout(teacher,1));
        assertThrows(AccessDeniedException.class,()->service.haltEarningPayout(student,1,"review")); assertThrows(AccessDeniedException.class,()->service.unhaltEarningPayout(student,1));
        assertThrows(AccessDeniedException.class,()->service.withdrawAllEarningsForInstructor(student,bank)); assertThrows(AccessDeniedException.class,()->service.withdrawSavedAccount(student));
        assertThrows(AccessDeniedException.class,()->service.earningsPage(student,0,10)); assertThrows(AccessDeniedException.class,()->service.payoutQuote(admin)); assertThrows(AccessDeniedException.class,()->service.payoutHistory(student)); verifyNoInteractions(repo);
    }
    @Test void settleEligibleAndIgnoreAlreadyPaid() {
        var e=earning(1,"unpaid","success",null); when(repo.findById(1)).thenReturn(Optional.of(e));
        service.settleEarningPayout(admin,1); assertEquals("paid",e.getPayoutStatus()); verify(repo).save(e);
        service.settleEarningPayout(admin,1); verify(repo,times(1)).save(e);
    }
    @Test void rejectsMissingAndIneligibleSettlement() {
        assertThrows(ResourceNotFoundException.class,()->service.settleEarningPayout(admin,1));
        var e=earning(1,"unpaid","success","pending"); when(repo.findById(1)).thenReturn(Optional.of(e));
        assertThrows(IllegalStateException.class,()->service.settleEarningPayout(admin,1)); assertEquals("unpaid",e.getPayoutStatus()); verify(repo,never()).save(any());
    }
    @Test void holdAndReleaseUpdatesAuditAndHistory() {
        var e=earning(1,"unpaid","success",null); when(repo.findById(1)).thenReturn(Optional.of(e));
        service.haltEarningPayout(admin,1,"Review"); assertEquals("halted",e.getPayoutStatus()); verify(history).applyAdminHoldState(e,true,"Review");
        service.unhaltEarningPayout(admin,1,"Resolved"); assertEquals("unpaid",e.getPayoutStatus()); verify(history).applyAdminHoldState(e,false,"Resolved"); verify(repo,times(2)).save(e);
    }
    @Test void holdAndReleaseRejectInvalidTransitions() {
        var e=earning(1,"paid","success",null); when(repo.findById(1)).thenReturn(Optional.of(e));
        assertThrows(IllegalStateException.class,()->service.haltEarningPayout(admin,1,"Review")); assertThrows(IllegalStateException.class,()->service.unhaltEarningPayout(admin,1));
        assertThrows(IllegalArgumentException.class,()->service.haltEarningPayout(admin,1," ")); assertThrows(IllegalArgumentException.class,()->service.unhaltEarningPayout(admin,1," "));
        assertThrows(ResourceNotFoundException.class,()->service.haltEarningPayout(admin,99,"Review")); assertThrows(ResourceNotFoundException.class,()->service.unhaltEarningPayout(admin,99)); verify(repo,never()).save(any());
    }
    @Test void simulatedWithdrawalSettlesOnlyEligibleRows() {
        var eligible=earning(1,"unpaid","success",null); var blocked=earning(2,"unpaid","success","pending"); var paid=earning(3,"paid","success",null);
        when(repo.findByInstructorIdOrderByCreatedAtDesc(1)).thenReturn(List.of(eligible,blocked,paid));
        var result=service.withdrawAllEarningsForInstructor(teacher,bank); assertEquals(true,result.get("success")); assertEquals(0,BigDecimal.valueOf(80).compareTo((BigDecimal)result.get("amountWithdrawn"))); assertEquals(1,result.get("itemsSettled")); assertTrue(result.get("utrNumber").toString().startsWith("IMPS-SIM-"));
        assertEquals("paid",eligible.getPayoutStatus()); assertEquals("unpaid",blocked.getPayoutStatus()); verify(repo).save(eligible); verify(repo,never()).save(blocked);
    }
    @Test void withdrawalValidationAndNoEligibleEarnings() {
        assertThrows(IllegalArgumentException.class,()->service.withdrawAllEarningsForInstructor(teacher)); assertThrows(IllegalArgumentException.class,()->service.withdrawAllEarningsForInstructor(teacher,null));
        assertThrows(IllegalArgumentException.class,()->service.withdrawAllEarningsForInstructor(teacher,new BankPayoutRequest("1","bad","X"))); assertThrows(IllegalStateException.class,()->service.withdrawSavedAccount(teacher));
        when(repo.findByInstructorIdOrderByCreatedAtDesc(1)).thenReturn(List.of()); assertThrows(IllegalStateException.class,()->service.withdrawAllEarningsForInstructor(teacher,bank));
    }
    @Test void quoteAndPagedLedger() {
        var totals=mock(InstructorEarningRepository.EarningsTotals.class); when(totals.getGross()).thenReturn(BigDecimal.valueOf(100)); when(totals.getCommission()).thenReturn(BigDecimal.valueOf(20)); when(totals.getNet()).thenReturn(BigDecimal.valueOf(80)); when(totals.getUnpaid()).thenReturn(BigDecimal.valueOf(80));
        when(repo.summarize(1)).thenReturn(totals); when(repo.summarize(null)).thenReturn(totals);
        var row=earning(1,"unpaid","success",null); when(repo.findLedger(1,PageRequest.of(0,10))).thenReturn(new PageImpl<>(List.of(row))); when(repo.findLedger(null,PageRequest.of(0,10))).thenReturn(new PageImpl<>(List.of(row)));
        assertEquals(0,BigDecimal.valueOf(80).compareTo((BigDecimal)service.payoutQuote(teacher).get("netPayout"))); assertEquals(1L,service.earningsPage(teacher,0,10).get("totalElements")); assertEquals(1L,service.earningsPage(admin,0,10).get("totalElements"));
        assertThrows(IllegalArgumentException.class,()->service.earningsPage(teacher,-1,10)); assertThrows(IllegalArgumentException.class,()->service.earningsPage(teacher,0,201));
    }
}
