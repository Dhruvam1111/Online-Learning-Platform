package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.service.*;
import com.olp.exception.*;
import com.olp.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.context.ApplicationEventPublisher;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class InstructorPayoutStatementServiceBatch105Test {

    final InstructorPayoutStatementRepository statements=mock(InstructorPayoutStatementRepository.class);
    final WalletRepository locks=mock(WalletRepository.class);
    final InstructorPayoutStatementService service=new InstructorPayoutStatementService(statements,mock(CourseRepository.class),mock(PaymentRepository.class),mock(InstructorPayoutRepository.class),mock(UserRepository.class),locks,mock(PaymentPolicyService.class),mock(FinancialGovernanceService.class),mock(InstructorPayoutAccountService.class),mock(PaymentAuditService.class),mock(PayoutStatementPdfRenderer.class));
    User user(int id,String role){User u=new User();u.setId(id);u.setRole(role);return u;}
    @Test void correctionCannotProceedWithoutStatementSeries(){User u=user(1,"instructor");InstructorPayoutStatement s=new InstructorPayoutStatement();s.setInstructor(u);s.setStatementSeriesKey("series-1");when(statements.findByIdWithUsers(9)).thenReturn(Optional.of(s));PayoutStatementCorrectionRequest r=new PayoutStatementCorrectionRequest();r.setCorrectionReason("Corrected calculation");assertThrows(ResourceNotFoundException.class,()->service.correctStatement(u,9,r));verify(locks).lockStudent(1);verify(statements,never()).save(any());}
    @Test void invalidPeriodTypeRejectedBeforeReadingStatements(){assertThrows(IllegalArgumentException.class,()->service.listStatements(user(1,"admin"),null,true,"weekly",0,10));verifyNoInteractions(statements);}
    @Test void adminWithoutTargetUsesOwnIdentity(){User a=user(1,"admin");assertSame(a,ReflectionTestUtils.invokeMethod(service,"resolveTargetInstructor",a,(Integer)null));}

}
