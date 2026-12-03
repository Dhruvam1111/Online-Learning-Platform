package com.olp.service;
import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.service.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ExamMonitoringServiceBatch65Test {
    private final ExamRepository exams = mock(ExamRepository.class);
    private final ExamMonitoringConfigRepository configs = mock(ExamMonitoringConfigRepository.class);
    private final CourseRepository courses = mock(CourseRepository.class);
    private final EnrollmentRepository enrollments = mock(EnrollmentRepository.class);
    private final ExamMonitoringService service = new ExamMonitoringService(exams, configs, mock(ExamAttemptRepository.class), courses, null, enrollments);
    private final User admin = new User("Admin", "admin@example.com", "hash", "admin");
    private final Exam exam = new Exam();

    @BeforeEach void setup() {
        Course course = new Course(); course.setId(3);
        exam.setId(4); exam.setTitle("Networks"); exam.setCourse(course); exam.setRequireEnrollment(true);
    }
    @Test void missingExamCannotBeReadOrConfigured() {
        when(exams.findById(4)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getMonitoringConfig(admin, 4, null));
        assertThrows(ResourceNotFoundException.class, () -> service.saveMonitoringConfig(admin, 4, new ExamMonitoringConfigRequest()));
    }
    @Test void unauthenticatedAndStudentCannotConfigureMonitoring() {
        assertThrows(InvalidCredentialsException.class, () -> service.saveMonitoringConfig(null, 4, new ExamMonitoringConfigRequest()));
        User student = new User("Student", "student@example.com", "hash", "student");
        assertThrows(AccessDeniedException.class, () -> service.saveMonitoringConfig(student, 4, new ExamMonitoringConfigRequest()));
    }
    @Test void defaultConfigIncludesConsentAndBrowserWarning() {
        when(exams.findById(4)).thenReturn(Optional.of(exam));
        when(configs.findByExamId(4)).thenReturn(Optional.empty());
        var response = service.getMonitoringConfig(admin, 4, false);
        assertEquals(3, response.getTabSwitchLimit());
        assertTrue(response.getRequireFullscreen());
        assertTrue(response.getConsentText().contains("Networks"));
        assertTrue(response.getFullscreenSupportWarning().startsWith("WARNING:"));
    }
    @Test void newMonitoringConfigDefaultsToWarnAndPersists() {
        when(exams.findById(4)).thenReturn(Optional.of(exam));
        when(configs.findByExamId(4)).thenReturn(Optional.empty());
        when(configs.save(any(ExamMonitoringConfig.class))).thenAnswer(inv -> inv.getArgument(0));
        ExamMonitoringConfigRequest request = new ExamMonitoringConfigRequest();
        request.setTabSwitchDetection(true); request.setTabSwitchLimit(5);
        request.setRequireFullscreen(true); request.setFullscreenExitLimit(2);
        request.setRequireScreenShare(false); request.setRequireWebcam(false);
        request.setRequireMicrophone(false); request.setRequireStudentConsent(true);
        request.setConsentText("Consent for monitoring");
        var response = service.saveMonitoringConfig(admin, 4, request);
        assertEquals("WARN", response.getUnsupportedBrowserPolicy());
        assertEquals(5, response.getTabSwitchLimit());
        assertEquals("Consent for monitoring", response.getConsentText());
        verify(configs).save(any(ExamMonitoringConfig.class));
    }
    @Test void instructorWithoutCourseAssociationIsDenied() {
        User instructor = new User("Teacher", "teacher@example.com", "hash", "instructor"); instructor.setId(7);
        Course course = new Course(); course.setId(3);
        when(courses.findById(3)).thenReturn(Optional.of(course));
        assertThrows(AccessDeniedException.class, () -> service.verifyCourseAssociation(3, instructor));
    }
}
