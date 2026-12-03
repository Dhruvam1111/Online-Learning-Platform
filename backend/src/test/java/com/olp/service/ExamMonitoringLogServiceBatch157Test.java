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
class ExamMonitoringLogServiceBatch157Test {

    final ExamAttemptRepository attempts=mock(ExamAttemptRepository.class);final ExamMonitoringEventRepository events=mock(ExamMonitoringEventRepository.class);final ExamMonitoringConfigRepository configs=mock(ExamMonitoringConfigRepository.class);final ExamMonitoringLogService service=new ExamMonitoringLogService(mock(ExamRepository.class),attempts,events,configs,mock(CourseInstructorRepository.class),mock(UserRepository.class));
    @Test void highSeverityAddsNewFlagWithoutReplacingExistingFlag(){User u=new User();u.setId(7);u.setRole("student");Exam e=new Exam();e.setId(9);ExamAttempt a=new ExamAttempt();a.setId(11);a.setStudent(u);a.setExam(e);a.setMonitoringFlags("TAB_SWITCH (HIGH)");a.setReviewStatus(ExamAttemptReviewStatus.PENDING);a.setFullscreenExitCount(null);when(attempts.findById(11)).thenReturn(Optional.of(a));when(events.save(any(ExamMonitoringEvent.class))).thenAnswer(i->i.getArgument(0));var request=new RecordMonitoringEventRequest(MonitoringEventType.FULLSCREEN_EXIT,MonitoringSeverity.HIGH,LocalDateTime.of(2026,1,1,10,0),null,null,null);service.recordMonitoringEvent(u,11,request);assertEquals(1,a.getFullscreenExitCount());assertEquals("TAB_SWITCH (HIGH); FULLSCREEN_EXIT (HIGH)",a.getMonitoringFlags());assertEquals(ExamAttemptReviewStatus.PENDING,a.getReviewStatus());verify(attempts).save(a);}
    @Test void nullPrincipalCannotResolveUser(){Authentication auth=mock(Authentication.class);when(auth.getPrincipal()).thenReturn(null);assertThrows(InvalidCredentialsException.class,()->service.resolveUser(auth));}

}
