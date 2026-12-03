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
class InstructorRosterServiceBatch217Test {

    @Test void quizTimestampBecomesLatestActivity() throws Exception {JdbcTemplate jdbc=mock(JdbcTemplate.class);InstructorRosterService service=new InstructorRosterService(null,null,null,null,null,null,null,null,null,jdbc);ResultSet rs=mock(ResultSet.class);LocalDateTime time=LocalDateTime.of(2026,1,2,10,0);when(rs.getInt("student_id")).thenReturn(216);when(rs.getTimestamp("max_at")).thenReturn(java.sql.Timestamp.valueOf(time));doAnswer(i->{org.springframework.jdbc.core.RowCallbackHandler handler=i.getArgument(1);handler.processRow(rs);return null;}).when(jdbc).query(contains("FROM quiz_attempts"),any(org.springframework.jdbc.core.RowCallbackHandler.class),any(Object[].class));Map<Integer,LocalDateTime> result=org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"fetchLastActivityMap",217,List.of(216));assertEquals(time,result.get(216));}

}
