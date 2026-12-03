package com.olp.service;
import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.*;
import java.time.*;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InstructorRosterServiceBatch74Test {
@Test void combinesLatestActivityFromAllFiveQuerySources() throws Exception {
    var jdbc = mock(org.springframework.jdbc.core.JdbcTemplate.class);
    var roster = new InstructorRosterService(null,null,null,null,null,null,null,null,null,jdbc);
    java.sql.ResultSet rs=mock(java.sql.ResultSet.class);
    LocalDateTime day=LocalDateTime.of(2026,1,1,12,0);
    when(rs.getInt("student_id")).thenReturn(7);
    when(rs.getTimestamp("max_at")).thenReturn(java.sql.Timestamp.valueOf(day),java.sql.Timestamp.valueOf(day.plusDays(3)),null,java.sql.Timestamp.valueOf(day.plusDays(1)),java.sql.Timestamp.valueOf(day.plusDays(2)));
    doAnswer(i->{org.springframework.jdbc.core.RowCallbackHandler h=i.getArgument(1);h.processRow(rs);return null;})
        .when(jdbc).query(anyString(),any(org.springframework.jdbc.core.RowCallbackHandler.class),eq(10),eq(7));
    Map<Integer,LocalDateTime> result=ReflectionTestUtils.invokeMethod(roster,"fetchLastActivityMap",10,List.of(7));
    assertEquals(Map.of(7,day.plusDays(3)),result);
    verify(jdbc,times(5)).query(anyString(),any(org.springframework.jdbc.core.RowCallbackHandler.class),eq(10),eq(7));
}
@Test void toleratesMissingActivityTables() {
    var jdbc=mock(org.springframework.jdbc.core.JdbcTemplate.class);
    var roster=new InstructorRosterService(null,null,null,null,null,null,null,null,null,jdbc);
    doThrow(new IllegalStateException("missing activity table")).when(jdbc).query(anyString(),any(org.springframework.jdbc.core.RowCallbackHandler.class),eq(10),eq(7));
    assertEquals(Map.of(),ReflectionTestUtils.invokeMethod(roster,"fetchLastActivityMap",10,List.of(7)));
    verify(jdbc,times(5)).query(anyString(),any(org.springframework.jdbc.core.RowCallbackHandler.class),eq(10),eq(7));
}
@Test void noStudentsMeansNoQueries() {
    var jdbc=mock(org.springframework.jdbc.core.JdbcTemplate.class);
    var roster=new InstructorRosterService(null,null,null,null,null,null,null,null,null,jdbc);
    assertEquals(Map.of(),ReflectionTestUtils.invokeMethod(roster,"fetchLastActivityMap",10,List.of()));
    assertEquals(Map.of(),ReflectionTestUtils.invokeMethod(roster,"fetchLastActivityMap",10,null));
    verifyNoInteractions(jdbc);
}
}
