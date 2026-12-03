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
class InstructorPayoutStatementServiceBatch222Test {

    final InstructorPayoutStatementRepository statements=mock(InstructorPayoutStatementRepository.class);
    final PaymentPolicyService policies=mock(PaymentPolicyService.class);
    final InstructorPayoutStatementService service=new InstructorPayoutStatementService(statements,null,null,null,null,null,policies,mock(FinancialGovernanceService.class),null,null,null);
    User actor(){User u=new User();u.setId(222);u.setRole("instructor");return u;}
    @Test void invalidCorrectionReasonsNeverLoadStatement(){User u=actor();assertThrows(IllegalArgumentException.class,()->service.correctStatement(u,1,null));for(String reason:Arrays.asList(null," ","abc","abcd")){PayoutStatementCorrectionRequest req=new PayoutStatementCorrectionRequest();req.setCorrectionReason(reason);assertThrows(IllegalArgumentException.class,()->service.correctStatement(u,1,req));}verifyNoInteractions(statements);}
    @Test void paginationRejectsEveryOutOfRangeBoundary(){User u=actor();for(int[] pair:new int[][]{{-1,1},{1000001,1},{0,0},{0,201}}){assertThrows(IllegalArgumentException.class,()->service.listStatements(u,null,true,null,pair[0],pair[1]));}verifyNoInteractions(statements);}
    @Test void blankAndExplicitAllPeriodReturnEmptyPage(){User u=actor();when(policies.current()).thenReturn(Map.of());when(statements.findByInstructorIdOrderByPeriodDesc(222)).thenReturn(List.of());for(String period:Arrays.asList(null," ","all","MONTHLY")){assertEquals(0L,((Number)service.listStatements(u,222,false,period,0,1).get("totalElements")).longValue());}}
    @Test void customPeriodRequiresBothDates(){for(String[] pair:new String[][]{{null,"2026-12-02"},{" ","2026-12-02"},{"2026-12-01",null},{"2026-12-01"," "}}){PayoutStatementGenerateRequest req=new PayoutStatementGenerateRequest();req.setMonth(" ");req.setStartDate(pair[0]);req.setEndDate(pair[1]);assertThrows(IllegalArgumentException.class,()->org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"resolvePeriodWindow",req));}}

}
