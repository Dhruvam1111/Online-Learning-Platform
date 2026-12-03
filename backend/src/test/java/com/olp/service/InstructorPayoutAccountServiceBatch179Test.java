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
class InstructorPayoutAccountServiceBatch179Test {

    final InstructorPayoutAccountRepository accounts=mock(InstructorPayoutAccountRepository.class);final WalletRepository locks=mock(WalletRepository.class);
    final InstructorPayoutAccountService service=new InstructorPayoutAccountService(accounts,mock(UserRepository.class),locks,null,null);
    @Test void shortVerificationReasonIsRejectedBeforeLocking(){User u=new User();u.setId(71);u.setRole("admin");var req=new PayoutAccountVerificationRequest();req.setReason("bad");assertEquals("Verification reason (at least 5 characters) is required.",assertThrows(IllegalArgumentException.class,()->service.verifyAccount(u,72,req)).getMessage());verifyNoInteractions(accounts,locks);}
    @Test void shortUpiLocalPartMasksAllButFirstCharacter(){String result=org.springframework.test.util.ReflectionTestUtils.invokeMethod(InstructorPayoutAccountService.class,"maskUpiId","ab@bank");assertEquals("a•••@bank",result);}

}
