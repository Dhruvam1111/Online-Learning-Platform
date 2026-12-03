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
class InstructorPayoutServiceBatch165Test {

    final InstructorEarningRepository earnings=mock(InstructorEarningRepository.class);final InstructorPayoutService service=new InstructorPayoutService(earnings);
    @Test void oversizedPageIndexRejectedBeforeRepositoryQuery(){User u=new User();u.setId(1);u.setRole("admin");assertThrows(IllegalArgumentException.class,()->service.earningsPage(u,1000001,20));verifyNoInteractions(earnings);}
    @Test void instructorQuoteWithoutDebtOrWithholdingReturnsGross(){User u=new User();u.setId(1);u.setRole("instructor");var totals=mock(InstructorEarningRepository.EarningsTotals.class);when(totals.getUnpaid()).thenReturn(new java.math.BigDecimal("100.00"));when(earnings.summarize(1)).thenReturn(totals);var quote=service.payoutQuote(u);assertEquals(new java.math.BigDecimal("100.00"),quote.get("netPayout"));assertEquals(new java.math.BigDecimal("0.00"),quote.get("withholdingAmount"));}

}
