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
class InstructorPayoutStatementServiceBatch175Test {

    final InstructorPayoutStatementRepository statements=mock(InstructorPayoutStatementRepository.class);final PaymentPolicyService policies=mock(PaymentPolicyService.class);final FinancialGovernanceService governance=mock(FinancialGovernanceService.class);
    final InstructorPayoutStatementService service=new InstructorPayoutStatementService(statements,mock(CourseRepository.class),mock(PaymentRepository.class),mock(InstructorPayoutRepository.class),mock(UserRepository.class),mock(WalletRepository.class),policies,governance,mock(InstructorPayoutAccountService.class),mock(PaymentAuditService.class),mock(PayoutStatementPdfRenderer.class));
    User admin(){User u=new User();u.setId(71);u.setRole("admin");return u;}
    @Test void blankPeriodListsAllStatementsWithoutPeriodRestriction(){when(policies.current()).thenReturn(Map.of());var result=service.listStatements(admin(),null,false," ",0,20);assertEquals("ALL",result.get("periodType"));assertEquals(0L,result.get("totalElements"));assertEquals(List.of(),result.get("statements"));verify(statements).findAllOrderByPeriodDesc();}
    @Test void instructorCannotListAnotherInstructorsStatements(){User u=new User();u.setId(71);u.setRole("instructor");assertEquals("Instructors may only view their own payout statements.",assertThrows(org.springframework.security.access.AccessDeniedException.class,()->service.listStatements(u,72,true,null,0,20)).getMessage());verifyNoInteractions(statements,policies);}

}
