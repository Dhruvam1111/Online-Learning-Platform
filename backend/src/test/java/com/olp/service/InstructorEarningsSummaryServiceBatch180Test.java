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
class InstructorEarningsSummaryServiceBatch180Test {

    @Test void blankPeriodWithExplicitEndDateBecomesCustom(){String period=org.springframework.test.util.ReflectionTestUtils.invokeMethod(InstructorEarningsSummaryService.class,"normalizePeriod"," ",null,"2026-01-02");assertEquals("CUSTOM",period);}
    @Test void explicitPeriodWithBlankDateFiltersIsPreserved(){String period=org.springframework.test.util.ReflectionTestUtils.invokeMethod(InstructorEarningsSummaryService.class,"normalizePeriod"," 30d "," "," ");assertEquals("30D",period);}
    @Test void customRangeRejectsReversedDates(){var ex=assertThrows(IllegalArgumentException.class,()->org.springframework.test.util.ReflectionTestUtils.invokeMethod(InstructorEarningsSummaryService.class,"resolveDateWindow","CUSTOM","2026-01-03","2026-01-02"));assertEquals("startDate must be before or equal to endDate",ex.getMessage());}

}
