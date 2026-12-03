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
class ExamMonitoringLogServiceBatch239Test {

    @Test void missingTabCountDoesNotMaskFullscreenBreach(){var s=new ExamMonitoringLogService(null,null,null,null,null,null);ExamAttempt a=mock(ExamAttempt.class);when(a.getReviewStatus()).thenReturn(ExamAttemptReviewStatus.NONE);when(a.getFullscreenExitCount()).thenReturn(1);assertTrue(s.calculateIsFlagged(a,List.of()));when(a.getFullscreenExitCount()).thenReturn(0);assertFalse(s.calculateIsFlagged(a,List.of()));}

}
