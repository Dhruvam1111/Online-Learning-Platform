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
class ExamMonitoringLogServiceBatch117Test {

    final UserRepository users=mock(UserRepository.class);
    final ExamAttemptRepository attempts=mock(ExamAttemptRepository.class);
    final ExamMonitoringEventRepository events=mock(ExamMonitoringEventRepository.class);
    final ExamMonitoringLogService service=new ExamMonitoringLogService(mock(ExamRepository.class),attempts,events,mock(ExamMonitoringConfigRepository.class),mock(CourseInstructorRepository.class),users);
    @Test void unknownEmailPrincipalCannotResolveUser(){Authentication auth=mock(Authentication.class);when(auth.getPrincipal()).thenReturn("gone@example.test");when(users.findByEmail("gone@example.test")).thenReturn(Optional.empty());assertEquals("User not found: gone@example.test",assertThrows(InvalidCredentialsException.class,()->service.resolveUser(auth)).getMessage());}
    @Test void nonexistentAttemptCannotRecordMonitoringEvent(){RecordMonitoringEventRequest request=new RecordMonitoringEventRequest();request.setEventType(MonitoringEventType.TAB_SWITCH);when(attempts.findById(4)).thenReturn(Optional.empty());assertEquals("Exam attempt not found: 4",assertThrows(ResourceNotFoundException.class,()->service.recordMonitoringEvent(new User(),4,request)).getMessage());verifyNoInteractions(events);}

}
