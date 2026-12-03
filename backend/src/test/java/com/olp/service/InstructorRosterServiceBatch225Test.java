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
class InstructorRosterServiceBatch225Test {

    @Test void activityAggregationKeepsMostRecentTimestampAcrossSources() throws Exception {
        JdbcTemplate jdbc=mock(JdbcTemplate.class);InstructorRosterService service=new InstructorRosterService(null,null,null,null,null,null,null,null,null,jdbc);
        LocalDateTime old=LocalDateTime.of(2026,1,1,10,0), recent=old.plusDays(2);
        ResultSet rs=mock(ResultSet.class);when(rs.getInt("student_id")).thenReturn(225);when(rs.getTimestamp("max_at")).thenReturn(java.sql.Timestamp.valueOf(old),null,java.sql.Timestamp.valueOf(recent),java.sql.Timestamp.valueOf(old),null);
        doAnswer(i->{org.springframework.jdbc.core.RowCallbackHandler handler=i.getArgument(1);handler.processRow(rs);return null;}).when(jdbc).query(anyString(),any(org.springframework.jdbc.core.RowCallbackHandler.class),any(Object[].class));
        Map<Integer,LocalDateTime> actual=org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"fetchLastActivityMap",224,List.of(225));assertEquals(Map.of(225,recent),actual);verify(jdbc,times(5)).query(anyString(),any(org.springframework.jdbc.core.RowCallbackHandler.class),any(Object[].class));
    }

}
