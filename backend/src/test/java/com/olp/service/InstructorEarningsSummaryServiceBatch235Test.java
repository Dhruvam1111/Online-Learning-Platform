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
class InstructorEarningsSummaryServiceBatch235Test {

    @Test void malformedAndMissingRatesUseFallback(){var s=new InstructorEarningsSummaryService(null,null,null,null,null,null,null,null);var fallback=new java.math.BigDecimal("0.20");Map<String,Object> nullValue=new HashMap<>();nullValue.put("rate",null);for(Map<String,Object> values:Arrays.<Map<String,Object>>asList(null,Map.of(),nullValue,Map.of("rate","bad"))){assertEquals(fallback,org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"extractRate",values,"rate",fallback));}assertEquals(new java.math.BigDecimal("0.15"),org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"extractRate",Map.of("rate","0.15"),"rate",fallback));}

}
