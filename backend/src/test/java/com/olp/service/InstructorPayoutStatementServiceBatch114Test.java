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
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class InstructorPayoutStatementServiceBatch114Test {

    final InstructorPayoutStatementRepository statements=mock(InstructorPayoutStatementRepository.class);
    final InstructorPayoutStatementService service=new InstructorPayoutStatementService(statements,mock(CourseRepository.class),mock(PaymentRepository.class),mock(InstructorPayoutRepository.class),mock(UserRepository.class),mock(WalletRepository.class),mock(PaymentPolicyService.class),mock(FinancialGovernanceService.class),mock(InstructorPayoutAccountService.class),mock(PaymentAuditService.class),mock(PayoutStatementPdfRenderer.class));
    User admin(){User user=new User();user.setId(1);user.setRole("admin");return user;}
    @Test void missingStatementCannotBeCorrected(){PayoutStatementCorrectionRequest request=new PayoutStatementCorrectionRequest();request.setCorrectionReason("Incorrect totals");when(statements.findByIdWithUsers(22)).thenReturn(Optional.empty());assertEquals("Payout statement not found: 22",assertThrows(ResourceNotFoundException.class,()->service.correctStatement(admin(),22,request)).getMessage());verify(statements,never()).save(any());}
    @Test void missingStatementHasNoVersionHistory(){when(statements.findByIdWithUsers(23)).thenReturn(Optional.empty());assertEquals("Payout statement not found: 23",assertThrows(ResourceNotFoundException.class,()->service.getStatementVersions(admin(),23)).getMessage());verify(statements,never()).findBySeriesKeyOrderByVersionDesc(anyString());}

}
