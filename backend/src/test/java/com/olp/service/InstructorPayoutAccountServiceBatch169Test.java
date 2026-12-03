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
class InstructorPayoutAccountServiceBatch169Test {

    final InstructorPayoutAccountRepository accounts=mock(InstructorPayoutAccountRepository.class);final UserRepository users=mock(UserRepository.class);final InstructorPayoutAccountService service=new InstructorPayoutAccountService(accounts,users,mock(WalletRepository.class),null,null);
    @Test void adminWithoutRequestedInstructorUsesOwnAccount(){User u=new User();u.setId(1);u.setRole("admin");u.setName("Administrator");when(accounts.findByInstructorId(1)).thenReturn(Optional.empty());var response=service.getCurrentAccount(u,null);assertEquals(1,response.getInstructorId());assertEquals("Administrator",response.getInstructorName());assertFalse(response.isConfigured());verifyNoInteractions(users);}
    @Test void ownAccountCanBeRequestedExplicitly(){User u=new User();u.setId(2);u.setRole("instructor");u.setName("Instructor");when(accounts.findByInstructorId(2)).thenReturn(Optional.empty());assertEquals(2,service.getCurrentAccount(u,2).getInstructorId());verify(accounts).findByInstructorId(2);}

}
