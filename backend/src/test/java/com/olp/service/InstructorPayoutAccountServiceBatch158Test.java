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
class InstructorPayoutAccountServiceBatch158Test {

    final InstructorPayoutAccountRepository accounts=mock(InstructorPayoutAccountRepository.class);final InstructorPayoutAccountService service=new InstructorPayoutAccountService(accounts,mock(UserRepository.class),mock(WalletRepository.class),null,null);
    @Test void existingAccountWithBlankCredentialsIsNotEligible(){User u=new User();u.setId(7);u.setRole("instructor");InstructorPayoutAccount account=new InstructorPayoutAccount();account.setId(11);account.setInstructor(u);account.setGatewayAccountToken(" ");account.setMaskedPan(" ");account.setVerificationStatus("REVERIFICATION_REQUIRED");when(accounts.findByInstructorId(7)).thenReturn(Optional.of(account));var response=service.getCurrentAccount(u,7);assertTrue(response.isConfigured());assertFalse(response.isGatewayTokenized());assertFalse(response.isPanProvided());assertFalse(response.isEligibleForPayout());assertTrue(response.isReverificationRequired());}
    @Test void adminCanReadExistingAccountOfAnotherInstructor(){User admin=new User();admin.setId(7);admin.setRole("admin");User instructor=new User();instructor.setId(8);instructor.setName("Instructor");InstructorPayoutAccount account=new InstructorPayoutAccount();account.setInstructor(instructor);when(accounts.findByInstructorId(8)).thenReturn(Optional.of(account));assertEquals(8,service.getCurrentAccount(admin,8).getInstructorId());verify(accounts).findByInstructorId(8);}

}
