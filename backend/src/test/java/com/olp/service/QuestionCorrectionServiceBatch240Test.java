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
class QuestionCorrectionServiceBatch240Test {

    @Test void zeroAndAbsentTotalDoNotCapAwardedMarks(){var s=new QuestionCorrectionService(null,null,null,null,null,null,null,null,null,null,null,null,null,null,null);for(java.math.BigDecimal total:Arrays.asList(null,java.math.BigDecimal.ZERO)){assertEquals(new java.math.BigDecimal("11"),org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"calculateNewScore",java.math.BigDecimal.TEN,total,java.math.BigDecimal.ONE,QuestionCorrectionPolicy.AWARD_FULL_MARKS));}assertEquals(java.math.BigDecimal.TEN,org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"calculateNewScore",java.math.BigDecimal.TEN,java.math.BigDecimal.TEN,java.math.BigDecimal.TEN,QuestionCorrectionPolicy.DROP_AND_RESCALE));}

}
