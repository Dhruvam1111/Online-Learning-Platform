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
class AutoGradingServiceBatch236Test {

    @Test void nonpositiveCustomToleranceDoesNotOverrideQuestionTolerance(){var s=new AutoGradingService();var p=new GradingPolicy();var tolerance=new java.math.BigDecimal("0.15");for(String v:List.of("0","-1")){p.setCustomTolerance(new java.math.BigDecimal(v));assertEquals(tolerance,org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"resolveTolerance",tolerance,p));}p.setCustomTolerance(new java.math.BigDecimal("0.25"));assertEquals(new java.math.BigDecimal("0.25"),org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"resolveTolerance",tolerance,p));}

}
