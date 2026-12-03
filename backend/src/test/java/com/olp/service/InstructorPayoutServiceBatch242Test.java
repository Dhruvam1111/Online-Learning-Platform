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
class InstructorPayoutServiceBatch242Test {

    final InstructorEarningRepository earnings=mock(InstructorEarningRepository.class);final InstructorPayoutAccountService verified=mock(InstructorPayoutAccountService.class);final InstructorPayoutService s=new InstructorPayoutService(earnings);{org.springframework.test.util.ReflectionTestUtils.setField(s,"payoutAccountService",verified);}final User u=new User();final InstructorEarning e=new InstructorEarning();final PaymentGateway gateway=mock(PaymentGateway.class);
    void setup(){u.setId(242);u.setName("Instructor");u.setRole("instructor");e.setId(243);e.setNetInstructorEarning(new java.math.BigDecimal("100.00"));e.setPayoutStatus("unpaid");Payment p=new Payment();p.setStatus("success");e.setPayment(p);when(earnings.findByInstructorIdOrderByCreatedAtDesc(242)).thenReturn(List.of(e));InstructorPayoutAccount a=new InstructorPayoutAccount();a.setMaskedAccount("•••• 1234");a.setGatewayAccountToken("test-token");a.setBankName("Test Bank");a.setIfscCode("TEST0001234");when(verified.findAndEnforceVerifiedAccountForPayout(u)).thenReturn(Optional.of(a));org.springframework.test.util.ReflectionTestUtils.setField(s,"accounts",mock(BankAccountService.class));org.springframework.test.util.ReflectionTestUtils.setField(s,"gateway",gateway);}
    @Test void savedDestinationRejectsDifferentAccountAndIfsc(){setup();for(BankPayoutRequest request:List.of(new BankPayoutRequest("123456789","TEST0001234","Test Bank"),new BankPayoutRequest("123451234","TEST0009999","Test Bank"))){assertThrows(IllegalArgumentException.class,()->s.withdrawAllEarningsForInstructor(u,request));}verifyNoInteractions(gateway);verify(earnings,never()).save(any());}
    @Test void missingProviderConfirmationLeavesEarningUnpaid(){setup();for(String ref:Arrays.asList(null," ")){when(gateway.transferPayout(eq("test-token"),any(java.math.BigDecimal.class),eq("INR"),anyString())).thenReturn(ref);assertEquals("Provider did not confirm payout; please retry later.",assertThrows(IllegalStateException.class,()->s.withdrawSavedAccount(u)).getMessage());}assertEquals("unpaid",e.getPayoutStatus());verify(earnings,never()).save(any());}
    @Test void confirmedPayoutDeductsDebtAndWithholding(){setup();var royalties=mock(RoyaltyRefundService.class);var governance=mock(FinancialGovernanceService.class);when(royalties.debt(242)).thenReturn(new java.math.BigDecimal("20.00"));when(governance.withholdingRate()).thenReturn(new java.math.BigDecimal("0.10"));org.springframework.test.util.ReflectionTestUtils.setField(s,"royalties",royalties);org.springframework.test.util.ReflectionTestUtils.setField(s,"governance",governance);when(gateway.transferPayout(eq("test-token"),eq(new java.math.BigDecimal("72.00")),eq("INR"),anyString())).thenReturn("test-transfer");var r=s.withdrawAllEarningsForInstructor(u,new BankPayoutRequest("123451234","TEST0001234","Test Bank"));assertEquals(new java.math.BigDecimal("72.00"),r.get("amountWithdrawn"));assertEquals(new java.math.BigDecimal("8.00"),r.get("withholdingAmount"));verify(royalties).recovered(242,"test-transfer",new java.math.BigDecimal("20.00"));assertEquals("paid",e.getPayoutStatus());verify(earnings).save(e);}

}
