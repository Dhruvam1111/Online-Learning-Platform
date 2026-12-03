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
class ExamMonitoringLogServiceBatch253Test {

    @Test void legacyNullActivityCountersIncrementAndPreserveExplicitTimestamp(){
        var attempts=mock(ExamAttemptRepository.class);var events=mock(ExamMonitoringEventRepository.class);var configs=mock(ExamMonitoringConfigRepository.class);var service=new ExamMonitoringLogService(null,attempts,events,configs,null,null);User admin=new User();admin.setId(253);admin.setRole("admin");Exam exam=new Exam();exam.setId(254);ExamAttempt a=new ExamAttempt();a.setId(255);a.setExam(exam);org.springframework.test.util.ReflectionTestUtils.setField(a,"tabSwitchCount",null);org.springframework.test.util.ReflectionTestUtils.setField(a,"fullscreenExitCount",null);when(attempts.findById(255)).thenReturn(Optional.of(a));when(configs.findByExamId(254)).thenReturn(Optional.empty());when(events.save(any(ExamMonitoringEvent.class))).thenAnswer(i->i.getArgument(0));
        LocalDateTime time=LocalDateTime.of(2026,12,1,10,30);var tab=new RecordMonitoringEventRequest(MonitoringEventType.TAB_SWITCH,MonitoringSeverity.HIGH,time,2,null,"tab");var full=new RecordMonitoringEventRequest(MonitoringEventType.FULLSCREEN_EXIT,MonitoringSeverity.HIGH,time,2,null,"fullscreen");assertEquals(time,service.recordMonitoringEvent(admin,255,tab).getEventTimestamp());assertEquals(time,service.recordMonitoringEvent(admin,255,full).getEventTimestamp());assertEquals(1,a.getTabSwitchCount());assertEquals(1,a.getFullscreenExitCount());assertEquals(ExamAttemptReviewStatus.PENDING,a.getReviewStatus());assertTrue(a.getMonitoringFlags().contains("TAB_SWITCH"));assertTrue(a.getMonitoringFlags().contains("FULLSCREEN_EXIT"));verify(attempts,times(2)).save(a);
    }

}
