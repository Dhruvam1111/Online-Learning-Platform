package com.olp.service;

import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.exception.*;
import com.olp.repository.*;
import org.junit.jupiter.api.*;
import org.springframework.security.access.AccessDeniedException;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ExamActivityLogServiceAdditionalTest {
    private ExamAttemptRepository attempts;
    private ExamMonitoringLogRepository logs;
    private ExamMonitoringConfigRepository configs;
    private ExamQuestionRepository questions;
    private CourseInstructorRepository instructors;
    private ExamActivityLogService service;
    private User student;
    private Exam exam;
    private ExamAttempt attempt;
    @BeforeEach void setup() {
        attempts = mock(ExamAttemptRepository.class);
        logs = mock(ExamMonitoringLogRepository.class);
        configs = mock(ExamMonitoringConfigRepository.class);
        questions = mock(ExamQuestionRepository.class);
        instructors = mock(CourseInstructorRepository.class);
        service = new ExamActivityLogService(attempts, logs, configs, questions, instructors);
        student = new User(); student.setId(101); student.setRole("student");
        Course course = new Course(); course.setId(10);
        exam = new Exam(); exam.setId(201); exam.setCourse(course);
        attempt = new ExamAttempt(exam, student, 1, LocalDateTime.now(), LocalDateTime.now().plusHours(1));
        attempt.setId(301);
        when(attempts.findById(301)).thenReturn(Optional.of(attempt));
    }
    private ExamMonitoringEventResponse event(String type) {
        ExamMonitoringEventRequest req = new ExamMonitoringEventRequest();
        req.setEventType(type); req.setDurationSeconds(-3);
        return service.recordMonitoringEvent(student, 301, req);
    }
    @Test void tabWarningThenViolationAndNoDuplicateFlags() {
        ExamMonitoringConfig config = new ExamMonitoringConfig(); config.setTabSwitchLimit(2);
        when(configs.findByExamId(201)).thenReturn(Optional.of(config));
        assertEquals("WARNING", event(" window_blur ").getSeverity());
        ExamMonitoringEventResponse result = event("TAB_SWITCH");
        assertEquals("VIOLATION", result.getSeverity());
        assertEquals("TAB_SWITCH_LIMIT_EXCEEDED", result.getRuleTriggered());
        assertEquals(0, result.getDurationSeconds());
        assertTrue(result.getRequiresAction());
        event("TAB_SWITCH");
        assertEquals("FLAG_TAB_SWITCH_EXCEEDED", attempt.getMonitoringFlags());
        verify(logs, times(3)).save(any(ExamMonitoringLog.class));
    }
    @Test void fullscreenWarningsAndCombinedFlags() {
        ExamMonitoringConfig config = new ExamMonitoringConfig(); config.setFullscreenExitLimit(2);
        when(configs.findByExamId(201)).thenReturn(Optional.of(config));
        attempt.setMonitoringFlags("FLAG_TAB_SWITCH_EXCEEDED");
        assertEquals("WARNING", event("FULLSCREEN_EXIT").getSeverity());
        assertEquals("FULLSCREEN_EXIT_LIMIT_EXCEEDED", event("FULLSCREEN_EXIT").getRuleTriggered());
        assertEquals("FLAG_TAB_SWITCH_EXCEEDED,FLAG_FULLSCREEN_EXITS_EXCEEDED", attempt.getMonitoringFlags());
    }
    @Test void disabledMonitoringOnlyRecordsInformation() {
        ExamMonitoringConfig config = new ExamMonitoringConfig();
        config.setTabSwitchDetection(false); config.setRequireFullscreen(false);
        config.setTabSwitchLimit(null); config.setFullscreenExitLimit(null);
        when(configs.findByExamId(201)).thenReturn(Optional.of(config));
        ExamMonitoringEventResponse tab = event("TAB_SWITCH");
        assertEquals("INFO", tab.getSeverity()); assertEquals(3, tab.getMaxTabSwitches());
        ExamMonitoringEventResponse fs = event("FULLSCREEN_EXIT");
        assertEquals("INFO", fs.getSeverity()); assertEquals(2, fs.getMaxFullscreenExits());
    }
    @Test void screenSharingTracksStartStopAndTermination() {
        assertTrue(event("SCREEN_SHARE_START").getScreenShareActive());
        assertEquals("WARNING", event("SCREEN_SHARE_STOP").getSeverity());
        assertFalse(attempt.getScreenShareActive());
        ExamMonitoringEventResponse result = event("SCREEN_SHARE_TERMINATED");
        assertEquals("SCREEN_SHARE_UNEXPECTED_TERMINATION", result.getRuleTriggered());
        assertEquals("FLAG_SCREEN_SHARE_TERMINATED", attempt.getMonitoringFlags());
    }
    @Test void consentCanBeGrantedAndRevoked() {
        when(attempts.save(attempt)).thenReturn(attempt);
        assertSame(attempt, service.recordScreenShareConsent(student, 301, new ScreenShareConsentRequest(true)));
        assertTrue(attempt.getScreenShareConsentGiven()); assertNotNull(attempt.getScreenShareConsentAt());
        service.recordScreenShareConsent(student, 301, null);
        assertFalse(attempt.getScreenShareConsentGiven()); assertNull(attempt.getScreenShareConsentAt());
        verify(logs, times(2)).save(any(ExamMonitoringLog.class));
    }
    @Test void validatesMissingUserAndEvent() {
        assertThrows(InvalidCredentialsException.class, () -> service.recordMonitoringEvent(null,301,null));
        assertThrows(IllegalArgumentException.class, () -> service.recordMonitoringEvent(student,301,null));
        assertThrows(IllegalArgumentException.class, () -> service.recordMonitoringEvent(student,301,new ExamMonitoringEventRequest()));
        assertThrows(InvalidCredentialsException.class, () -> service.getStudentAttemptQuestions(null,301));
        assertThrows(InvalidCredentialsException.class, () -> service.getAttemptLogs(null,301));
        assertThrows(InvalidCredentialsException.class, () -> service.recordScreenShareConsent(null,301,null));
        verifyNoInteractions(logs);
    }
    @Test void rejectsUnknownAndForeignAttempts() {
        User other = new User(); other.setId(999); other.setRole("student");
        assertThrows(ResourceNotFoundException.class, () -> service.getStudentAttemptQuestions(student,999));
        assertThrows(ResourceNotFoundException.class, () -> service.getAttemptLogs(student,999));
        assertThrows(ResourceNotFoundException.class, () -> service.recordScreenShareConsent(student,999,null));
        assertThrows(AccessDeniedException.class, () -> service.getStudentAttemptQuestions(other,301));
        assertThrows(AccessDeniedException.class, () -> service.recordScreenShareConsent(other,301,null));
        assertThrows(AccessDeniedException.class, () -> service.getAttemptLogs(other,301));
    }
    @Test void permitsAdminAndAssociatedInstructorToReadLogs() {
        User admin = new User(); admin.setId(999); admin.setRole("admin");
        User instructor = new User(); instructor.setId(888); instructor.setRole("instructor");
        when(instructors.existsByCourseIdAndInstructorId(10,888)).thenReturn(true);
        when(logs.findByAttemptIdOrderByTimestampAsc(301)).thenReturn(List.of());
        assertTrue(service.getAttemptLogs(admin,301).isEmpty());
        assertTrue(service.getAttemptLogs(instructor,301).isEmpty());
        verify(logs,times(2)).findByAttemptIdOrderByTimestampAsc(301);
    }
    private ExamQuestion question(int id, int order) {
        Question q = new Question(); q.setId(id); q.setQuestionText("Question " + id);
        q.setOptionsJson("[\"A\",\"B\",\"C\"]");
        ExamQuestion eq = new ExamQuestion(exam,q,1,BigDecimal.ONE,order); eq.setId(id+1000);
        return eq;
    }
    @Test void questionOrderingAndOptionPermutationIgnoreInvalidIndices() {
        when(questions.findByExamIdOrderByOrderIndexAsc(201)).thenReturn(List.of(question(1,1),question(2,2)));
        attempt.setQuestionOrder("2, bad, 999, 1");
        attempt.setOptionShuffleMap("{\"2\":[2,-1,9,0],\"1\":[]}");
        List<ExamQuestionItemDto> result = service.getStudentAttemptQuestions(student,301);
        assertEquals(List.of(2,1), result.stream().map(ExamQuestionItemDto::getQuestionId).toList());
        assertEquals("[\"C\",\"A\"]", result.get(0).getOptionsJson());
        assertEquals("[\"A\",\"B\",\"C\"]", result.get(1).getOptionsJson());
    }
    @Test void invalidShuffleMapFallsBackToOriginalOptions() {
        when(questions.findByExamIdOrderByOrderIndexAsc(201)).thenReturn(List.of(question(1,1)));
        attempt.setQuestionOrder("1"); attempt.setOptionShuffleMap("invalid json");
        assertEquals("[\"A\",\"B\",\"C\"]",service.getStudentAttemptQuestions(student,301).get(0).getOptionsJson());
    }
    @Test void defaultQuestionOrderUsesRepositoryOrder() {
        when(questions.findByExamIdOrderByOrderIndexAsc(201)).thenReturn(List.of(question(1,4)));
        attempt.setQuestionOrder("   ");
        assertEquals(4,service.getStudentAttemptQuestions(student,301).get(0).getOrderIndex());
    }
}
