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
class QuizServiceBatch238Test {

    @Test void passingMarksComparisonRequiresPositiveTotal(){var s=new QuizService(null,null,null,null,null,null,null,null);assertDoesNotThrow(()->org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"validatePassingVsTotalMarks",java.math.BigDecimal.TEN,java.math.BigDecimal.ZERO));assertDoesNotThrow(()->org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"validatePassingVsTotalMarks",java.math.BigDecimal.TEN,null));assertThrows(IllegalArgumentException.class,()->org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"validatePassingVsTotalMarks",java.math.BigDecimal.TEN,java.math.BigDecimal.ONE));}

}
