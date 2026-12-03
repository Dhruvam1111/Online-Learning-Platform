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
class InstructorRosterServiceBatch168Test {

    final InstructorRosterService service=new InstructorRosterService(null,null,null,null,null,null,null,null,null,null);
    @Test void missingActivityTimestampDoesNotOverwriteLatestActivity(){Map<Integer,LocalDateTime> times=new HashMap<>();LocalDateTime latest=LocalDateTime.of(2026,1,2,10,0);times.put(5,latest);org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"updateMaxTimestamp",times,5,(LocalDateTime)null);assertEquals(latest,times.get(5));org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"updateMaxTimestamp",times,6,(LocalDateTime)null);assertFalse(times.containsKey(6));}

}
