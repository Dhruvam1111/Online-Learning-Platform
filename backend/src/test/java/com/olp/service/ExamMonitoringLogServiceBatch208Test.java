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
class ExamMonitoringLogServiceBatch208Test {

    @Test void criticalEventsFlagUnreviewedAttemptsButNotClearedAttempts(){var service=new ExamMonitoringLogService(null,null,null,null,null,null);ExamAttempt a=new ExamAttempt();a.setReviewStatus(ExamAttemptReviewStatus.NONE);a.setTabSwitchCount(null);a.setFullscreenExitCount(null);a.setMonitoringFlags(null);ExamMonitoringEvent critical=new ExamMonitoringEvent();critical.setSeverity(MonitoringSeverity.CRITICAL);ExamMonitoringEvent low=new ExamMonitoringEvent();low.setSeverity(MonitoringSeverity.LOW);assertFalse(service.calculateIsFlagged(a,List.of(low)));assertTrue(service.calculateIsFlagged(a,List.of(low,critical)));assertEquals("CRITICAL",service.calculateHighestSeverity(List.of(low,critical)));a.setReviewStatus(ExamAttemptReviewStatus.CLEARED);assertFalse(service.calculateIsFlagged(a,List.of(critical)));}

}
