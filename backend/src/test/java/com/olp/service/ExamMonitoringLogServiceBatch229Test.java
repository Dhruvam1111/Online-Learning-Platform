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
class ExamMonitoringLogServiceBatch229Test {

    @Test void missingCountersInitializeAndRepeatedHighEventDoesNotDuplicateFlag(){ExamAttemptRepository attempts=mock(ExamAttemptRepository.class);ExamMonitoringEventRepository events=mock(ExamMonitoringEventRepository.class);ExamMonitoringConfigRepository configs=mock(ExamMonitoringConfigRepository.class);var service=new ExamMonitoringLogService(mock(ExamRepository.class),attempts,events,configs,mock(CourseInstructorRepository.class),mock(UserRepository.class));User admin=new User();admin.setId(229);admin.setRole("admin");Exam exam=new Exam();exam.setId(230);ExamAttempt a=new ExamAttempt();a.setId(231);a.setExam(exam);a.setStudent(null);a.setTabSwitchCount(null);a.setFullscreenExitCount(null);a.setMonitoringFlags(" ");a.setReviewStatus(null);when(attempts.findById(231)).thenReturn(Optional.of(a));when(configs.findByExamId(230)).thenReturn(Optional.empty());when(events.save(any(ExamMonitoringEvent.class))).thenAnswer(i->i.getArgument(0));RecordMonitoringEventRequest r=new RecordMonitoringEventRequest();r.setEventType(MonitoringEventType.FULLSCREEN_EXIT);r.setSeverity(MonitoringSeverity.HIGH);r.setEventTimestamp(LocalDateTime.of(2029,1,1,0,0));service.recordMonitoringEvent(admin,231,r);service.recordMonitoringEvent(admin,231,r);assertEquals(Integer.valueOf(2),a.getFullscreenExitCount());assertEquals(ExamAttemptReviewStatus.PENDING,a.getReviewStatus());assertEquals("FULLSCREEN_EXIT (HIGH)",a.getMonitoringFlags());verify(events,times(2)).save(any());}

}
