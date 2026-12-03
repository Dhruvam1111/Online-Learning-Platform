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
class InstructorPayoutServiceBatch184Test {

    final InstructorEarningRepository earnings=mock(InstructorEarningRepository.class);final InstructorPayoutAccountService verified=mock(InstructorPayoutAccountService.class);final InstructorPayoutService service=new InstructorPayoutService(earnings);{org.springframework.test.util.ReflectionTestUtils.setField(service,"payoutAccountService",verified);}
    final User instructor=new User();final InstructorEarning earning=new InstructorEarning();final InstructorPayoutAccount account=new InstructorPayoutAccount();
    void setup(){instructor.setId(184);instructor.setName("Instructor");instructor.setRole("instructor");earning.setId(185);earning.setNetInstructorEarning(new java.math.BigDecimal("100.00"));earning.setPayoutStatus("unpaid");Payment p=new Payment();p.setStatus("success");earning.setPayment(p);when(earnings.findByInstructorIdOrderByCreatedAtDesc(184)).thenReturn(List.of(earning));account.setMaskedAccount("****1234");account.setGatewayAccountToken("test-token");when(verified.findAndEnforceVerifiedAccountForPayout(instructor)).thenReturn(Optional.of(account));org.springframework.test.util.ReflectionTestUtils.setField(service,"accounts",mock(BankAccountService.class));}
    @Test void savedBankAccountUsesVerifiedDestination(){setup();account.setBankName("Test Bank");account.setIfscCode("TEST0001234");var result=service.withdrawSavedAccount(instructor);assertEquals("TEST0001234",result.get("ifscCode"));assertTrue(result.get("bankName").toString().startsWith("Test Bank"));assertEquals("paid",earning.getPayoutStatus());verify(earnings).save(earning);}
    @Test void savedUpiAccountUsesProviderName(){setup();account.setUpiProvider("TestPay");var result=service.withdrawSavedAccount(instructor);assertEquals("UPI",result.get("ifscCode"));assertTrue(result.get("bankName").toString().startsWith("UPI (TestPay)"));assertEquals(new java.math.BigDecimal("100.00"),result.get("amountWithdrawn"));}
    @Test void savedUpiAccountWithoutProviderUsesVpaLabel(){setup();var result=service.withdrawSavedAccount(instructor);assertTrue(result.get("bankName").toString().startsWith("UPI (VPA)"));verify(earnings).save(earning);}

}
