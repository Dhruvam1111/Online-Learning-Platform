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
class InstructorPayoutAccountServiceBatch214Test {

    final InstructorPayoutAccountRepository accounts=mock(InstructorPayoutAccountRepository.class);final PaymentGateway gateway=mock(PaymentGateway.class);final PaymentAuditService audit=mock(PaymentAuditService.class);final WalletRepository locks=mock(WalletRepository.class);final InstructorPayoutAccountService service=new InstructorPayoutAccountService(accounts,mock(UserRepository.class),locks,gateway,audit);
    void update(Integer previous,String status,String expected,int version){User u=new User();u.setId(214);u.setName("Test Instructor");u.setRole("instructor");InstructorPayoutAccount a=new InstructorPayoutAccount();a.setId(215);a.setInstructor(u);a.setVerificationVersion(previous);a.setVerificationStatus(status);a.setDetailsFingerprint("old");when(accounts.findByInstructorId(214)).thenReturn(Optional.of(a));when(accounts.save(a)).thenReturn(a);when(gateway.createMethodToken("upi")).thenReturn("simtok_test");PayoutAccountUpsertRequest r=new PayoutAccountUpsertRequest();r.setAccountType("UPI");r.setAccountHolderName("Test Instructor");r.setUpiId("testuser@bank");r.setPanNumber("ABCDE1234F");r.setConsent(true);var result=service.upsertPayoutAccount(u,r);assertEquals(expected,result.getVerificationStatus());assertEquals(Integer.valueOf(version),result.getVerificationVersion());verify(locks).lockStudent(214);verify(accounts).save(a);}
    @Test void existingPendingAccountWithoutVersionIncrementsDefault(){update(null,"PENDING","PENDING",2);}
    @Test void existingPendingAccountWithVersionIncrementsVersion(){update(3,"PENDING","PENDING",4);}
    @Test void verifiedAccountWithoutVersionRequiresReverification(){update(null,"VERIFIED","REVERIFICATION_REQUIRED",2);}

}
