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
class InstructorPayoutStatementServiceBatch150Test {

    final InstructorPayoutStatementRepository statements=mock(InstructorPayoutStatementRepository.class);
    final CourseRepository courses=mock(CourseRepository.class);
    final PaymentPolicyService policies=mock(PaymentPolicyService.class);
    final FinancialGovernanceService governance=mock(FinancialGovernanceService.class);
    final InstructorPayoutAccountService accounts=mock(InstructorPayoutAccountService.class);
    final PaymentAuditService audit=mock(PaymentAuditService.class);
    final WalletRepository locks=mock(WalletRepository.class);
    final InstructorPayoutStatementService service=new InstructorPayoutStatementService(statements,courses,mock(PaymentRepository.class),mock(InstructorPayoutRepository.class),mock(UserRepository.class),locks,policies,governance,accounts,audit,mock(PayoutStatementPdfRenderer.class));
    @Test void generatedStatementSnapshotsMaskedPayoutDetails(){User u=new User();u.setId(7);u.setRole("instructor");u.setName("Instructor");InstructorPayoutAccount account=new InstructorPayoutAccount();account.setAccountType("BANK");account.setMaskedAccount("****1234");account.setMaskedPan("ABCDE****F");when(accounts.findByInstructorId(7)).thenReturn(Optional.of(account));when(policies.current()).thenReturn(Map.of());when(governance.commissionTaxRate()).thenReturn(new java.math.BigDecimal("0.18"));when(governance.withholdingRate()).thenReturn(new java.math.BigDecimal("0.10"));when(statements.save(any(InstructorPayoutStatement.class))).thenAnswer(i->i.getArgument(0));PayoutStatementGenerateRequest req=new PayoutStatementGenerateRequest();req.setMonth("2026-01");var response=service.generateStatement(u,req);assertEquals("BANK ****1234",response.getMaskedPayoutAccount());assertEquals("ABCDE****F",response.getMaskedPan());verify(locks).lockStudent(7);verify(statements).save(any(InstructorPayoutStatement.class));}

}
