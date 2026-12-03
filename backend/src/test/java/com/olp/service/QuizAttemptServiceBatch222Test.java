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
class QuizAttemptServiceBatch222Test {

    final QuizAttemptService service=new QuizAttemptService(null,null,null,null,null,null);
    final LocalDateTime now=LocalDateTime.of(2026,12,2,10,0);
    @Test void independentWindowAndTimerDeadlines(){Quiz q=new Quiz();q.setTimeLimitMinutes(null);q.setAvailableUntil(now.plusMinutes(20));assertEquals(now.plusMinutes(20),service.computeExpiresAt(q,now));q.setAvailableUntil(null);assertNull(service.computeExpiresAt(q,now));q.setTimeLimitMinutes(10);assertEquals(now.plusMinutes(10),service.computeExpiresAt(q,now));q.setAvailableUntil(now.plusMinutes(5));assertEquals(now.plusMinutes(5),service.computeExpiresAt(q,now));q.setAvailableUntil(now.plusMinutes(15));assertEquals(now.plusMinutes(10),service.computeExpiresAt(q,now));}
    @Test void publishedQuizWithNoWindowAndInclusiveBoundaries(){Quiz q=new Quiz();q.setStatus(QuizStatus.PUBLISHED);q.setAvailableFrom(null);q.setAvailableUntil(null);assertDoesNotThrow(()->service.validateAvailabilityWindow(q,now));q.setAvailableFrom(now);q.setAvailableUntil(now);assertDoesNotThrow(()->service.validateAvailabilityWindow(q,now));assertThrows(IllegalStateException.class,()->service.validateAvailabilityWindow(q,now.minusSeconds(1)));assertThrows(IllegalStateException.class,()->service.validateAvailabilityWindow(q,now.plusSeconds(1)));}
    @Test void missingOrInvalidMaximumUsesSingleAttempt(){Quiz q=new Quiz();for(Integer count:Arrays.asList(null,0,-1,1,3)){q.setMaxAttempts(count);Integer actual=org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"resolveAllowedAttempts",q);assertEquals(Integer.valueOf(count==null||count<1?1:count),actual);}}
    @Test void timerWithoutStartDoesNotInventExpiration(){Quiz q=new Quiz();q.setTimeLimitMinutes(10);q.setAvailableUntil(now.plusMinutes(10));QuizAttempt a=new QuizAttempt();a.setStartedAt(null);a.setExpiresAt(null);assertFalse(service.isAttemptExpired(q,a,now));assertTrue(service.isAttemptExpired(q,a,now.plusMinutes(11)));}

}
