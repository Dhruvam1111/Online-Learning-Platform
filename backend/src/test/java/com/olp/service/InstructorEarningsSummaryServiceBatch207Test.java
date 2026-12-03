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
class InstructorEarningsSummaryServiceBatch207Test {

    @Test void instructorDebtAndWithholdingAreReadForSummaryAndTransactions(){var payments=mock(PaymentRepository.class);var earnings=mock(InstructorEarningRepository.class);var courses=mock(CourseRepository.class);var co=mock(CourseInstructorRepository.class);var governance=mock(FinancialGovernanceService.class);var royalties=mock(RoyaltyRefundService.class);var service=new InstructorEarningsSummaryService(payments,earnings,courses,co,null,governance,royalties,mock(UserRepository.class));User u=new User();u.setId(207);u.setRole("instructor");u.setAccountStatus("active");Course c=new Course();c.setId(208);c.setInstructor(u);when(courses.findById(208)).thenReturn(Optional.of(c));when(royalties.debt(207)).thenReturn(new java.math.BigDecimal("25"));when(governance.withholdingRate()).thenReturn(new java.math.BigDecimal("0.10"));var summary=service.getEarningsSummary(u,208,"ALL",null,null,null);assertEquals(new java.math.BigDecimal("25.00"),summary.getOutstandingRefundDebt());assertEquals(0L,summary.getConfirmedTransactionsCount());var page=service.getEarningsTransactions(u,208,"ALL",null,null,0,10);assertEquals(0,page.get("totalElements"));verify(governance,times(2)).withholdingRate();verify(royalties).debt(207);}

}
