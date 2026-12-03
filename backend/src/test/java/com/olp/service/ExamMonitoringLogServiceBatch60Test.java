package com.olp.service;

import com.olp.entity.*;
import com.olp.repository.*;
import com.olp.dto.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import java.util.*;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ExamMonitoringLogServiceBatch60Test {
    private final UserRepository users = mock(UserRepository.class);
    private final ExamMonitoringLogService service = new ExamMonitoringLogService(mock(ExamRepository.class),
            mock(ExamAttemptRepository.class), mock(ExamMonitoringEventRepository.class),
            mock(ExamMonitoringConfigRepository.class), mock(CourseInstructorRepository.class), users);

    @Test void unsupportedPrincipalWithoutNameIsRejected() {
        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(new Object());
        assertThrows(InvalidCredentialsException.class, () -> service.resolveUser(auth));
        verifyNoInteractions(users);
    }
    @Test void tabSwitchFlagsAttempt() {
        ExamAttempt attempt = mock(ExamAttempt.class);
        when(attempt.getTabSwitchCount()).thenReturn(1);
        assertTrue(service.calculateIsFlagged(attempt, null));
    }
    @Test void fullscreenExitFlagsAttempt() {
        ExamAttempt attempt = mock(ExamAttempt.class);
        when(attempt.getFullscreenExitCount()).thenReturn(1);
        assertTrue(service.calculateIsFlagged(attempt, null));
    }
    @Test void noEventsOrFlagsDoesNotFlagAttempt() {
        assertFalse(service.calculateIsFlagged(mock(ExamAttempt.class), null));
    }
    @Test void eventsWithoutSeverityHaveNoHighestSeverity() {
        ExamMonitoringEvent event = mock(ExamMonitoringEvent.class);
        assertNull(service.calculateHighestSeverity(List.of(event)));
    }
    @Test void criticalSeverityTakesPriority() {
        ExamMonitoringEvent low = mock(ExamMonitoringEvent.class);
        ExamMonitoringEvent critical = mock(ExamMonitoringEvent.class);
        when(low.getSeverity()).thenReturn(MonitoringSeverity.LOW);
        when(critical.getSeverity()).thenReturn(MonitoringSeverity.CRITICAL);
        assertEquals("CRITICAL", service.calculateHighestSeverity(List.of(low, critical)));
    }
}
