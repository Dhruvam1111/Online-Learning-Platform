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
class InstructorEarningsSummaryServiceBatch201Test {

    @Test void customPeriodsAndGroupingsUseExpectedDefaults(){Class<?> c=InstructorEarningsSummaryService.class;assertEquals("CUSTOM",org.springframework.test.util.ReflectionTestUtils.invokeMethod(c,"normalizePeriod",null,"2026-01-01",null));assertEquals("DAY",org.springframework.test.util.ReflectionTestUtils.invokeMethod(c,"normalizeGroupBy",null,"TODAY"));assertEquals("WEEK",org.springframework.test.util.ReflectionTestUtils.invokeMethod(c,"normalizeGroupBy"," ","90D"));assertEquals("MONTH",org.springframework.test.util.ReflectionTestUtils.invokeMethod(c,"normalizeGroupBy",null,"YTD"));assertThrows(IllegalArgumentException.class,()->org.springframework.test.util.ReflectionTestUtils.invokeMethod(c,"normalizeGroupBy","YEAR","ALL"));}
    @Test void invalidAndNullPolicyRatesFallBackToDefault(){Class<?> c=InstructorEarningsSummaryService.class;var fallback=new java.math.BigDecimal("0.20");Map<String,Object> nullable=new HashMap<>();nullable.put("rate",null);for(Map<String,Object> map:Arrays.asList(null,Map.<String,Object>of(),nullable,Map.<String,Object>of("rate","bad")))assertEquals(fallback,org.springframework.test.util.ReflectionTestUtils.invokeMethod(c,"extractRate",map,"rate",fallback));assertEquals(new java.math.BigDecimal("0.25"),org.springframework.test.util.ReflectionTestUtils.invokeMethod(c,"extractRate",Map.of("rate","0.25"),"rate",fallback));}

}
