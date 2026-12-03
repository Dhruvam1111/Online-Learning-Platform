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
class InstructorPayoutServiceBatch252Test {

    @Test void adminSettlementUsesVerifiedLegacyBankAccountAndRecordsTransfer(){
        var repo=mock(InstructorEarningRepository.class);var accounts=mock(BankAccountService.class);var gateway=mock(PaymentGateway.class);var audit=mock(PaymentAuditService.class);var service=new InstructorPayoutService(repo);
        User admin=new User();admin.setId(252);admin.setRole("admin");User instructor=new User();instructor.setId(253);instructor.setName("Instructor");instructor.setRole("instructor");
        Payment payment=new Payment();payment.setStatus("success");payment.setRefundStatus("none");InstructorEarning earning=new InstructorEarning();earning.setId(254);earning.setInstructor(instructor);earning.setPayment(payment);earning.setNetInstructorEarning(new java.math.BigDecimal("100.00"));earning.setPayoutStatus("unpaid");
        when(repo.findById(254)).thenReturn(Optional.of(earning));when(accounts.requireVerified(instructor)).thenReturn(Map.of("providerAccountToken","test-token","account","•••• 1234","bankName","Test Bank","ifscCode","TEST0001234"));when(gateway.transferPayout(eq("test-token"),eq(new java.math.BigDecimal("100.00")),eq("INR"),anyString())).thenReturn("transfer252");
        org.springframework.test.util.ReflectionTestUtils.setField(service,"accounts",accounts);org.springframework.test.util.ReflectionTestUtils.setField(service,"gateway",gateway);org.springframework.test.util.ReflectionTestUtils.setField(service,"audit",audit);
        service.settleEarningPayout(admin,254);assertEquals("paid",earning.getPayoutStatus());verify(repo).save(earning);verify(audit).record(eq("transfer252"),eq("payout.settled"),anyMap());verify(accounts).requireVerified(instructor);
    }
    @Test void savedBankDestinationCannotBeMissing(){
        var repo=mock(InstructorEarningRepository.class);var accounts=mock(BankAccountService.class);var service=new InstructorPayoutService(repo);User instructor=new User();instructor.setId(252);instructor.setRole("instructor");Payment p=new Payment();p.setStatus("success");p.setRefundStatus("none");InstructorEarning e=new InstructorEarning();e.setId(253);e.setPayment(p);e.setPayoutStatus("unpaid");e.setNetInstructorEarning(java.math.BigDecimal.TEN);when(repo.findByInstructorIdOrderByCreatedAtDesc(252)).thenReturn(List.of(e));when(accounts.requireVerified(instructor)).thenReturn(null);org.springframework.test.util.ReflectionTestUtils.setField(service,"accounts",accounts);
        assertEquals("Bank payout destination or saved verified account is required.",assertThrows(IllegalArgumentException.class,()->service.withdrawSavedAccount(instructor)).getMessage());verify(repo,never()).save(any());assertEquals("unpaid",e.getPayoutStatus());
    }

}
