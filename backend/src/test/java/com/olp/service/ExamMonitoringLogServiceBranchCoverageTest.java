package com.olp.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;

import com.olp.dto.RecordMonitoringEventRequest;
import com.olp.entity.Course;
import com.olp.entity.Exam;
import com.olp.entity.ExamAttempt;
import com.olp.entity.ExamAttemptReviewStatus;
import com.olp.entity.ExamMonitoringConfig;
import com.olp.entity.ExamMonitoringEvent;
import com.olp.entity.MonitoringEventType;
import com.olp.entity.MonitoringSeverity;
import com.olp.entity.User;
import com.olp.repository.CourseInstructorRepository;
import com.olp.repository.ExamAttemptRepository;
import com.olp.repository.ExamMonitoringConfigRepository;
import com.olp.repository.ExamMonitoringEventRepository;
import com.olp.repository.ExamRepository;
import com.olp.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ExamMonitoringLogServiceBranchCoverageTest {

    @Mock private ExamRepository examRepository;
    @Mock private ExamAttemptRepository examAttemptRepository;
    @Mock private ExamMonitoringEventRepository monitoringEventRepository;
    @Mock private ExamMonitoringConfigRepository monitoringConfigRepository;
    @Mock private CourseInstructorRepository courseInstructorRepository;
    @Mock private UserRepository userRepository;

    private ExamMonitoringLogService service;
    private User instructor;
    private User student;
    private User admin;
    private Course course;
    private Exam exam;
    private ExamAttempt attempt;

    @BeforeEach
    void setUp() {
        service = new ExamMonitoringLogService(
                examRepository, examAttemptRepository, monitoringEventRepository,
                monitoringConfigRepository, courseInstructorRepository, userRepository);

        instructor = new User("Inst", "inst@olp.com", "pw", "instructor");
        instructor.setId(1);
        student = new User("Stu", "stu@olp.com", "pw", "student");
        student.setId(2);
        admin = new User("Adm", "adm@olp.com", "pw", "ADMIN");
        admin.setId(3);

        course = new Course();
        course.setId(10);
        course.setInstructor(null);

        exam = new Exam();
        exam.setId(20);
        exam.setTitle("Midterm");
        exam.setCourse(course);

        attempt = new ExamAttempt();
        attempt.setId(100);
        attempt.setExam(exam);
        attempt.setStudent(null);
        attempt.setReviewStatus(null);
        attempt.setTabSwitchCount(null);
        attempt.setFullscreenExitCount(null);

        when(examRepository.findById(20)).thenReturn(Optional.of(exam));
        when(examAttemptRepository.findById(100)).thenReturn(Optional.of(attempt));
        when(monitoringEventRepository.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void monitoringListAndTimeline_nullFieldsAndAccessBranches() {
        // isInstructorOfCourse with course.instructor == null & co-instructor == true
        when(courseInstructorRepository.existsByCourseIdAndInstructorId(10, 1)).thenReturn(true);
        when(examAttemptRepository.findByExamId(20)).thenReturn(List.of(attempt));
        when(monitoringEventRepository.findByAttemptIdOrderByEventTimestampAsc(100)).thenReturn(List.of());

        var list = service.getExamAttemptMonitoringList(instructor, 20, false);
        assertEquals(1, list.size());
        assertNull(list.get(0).getStudentId());
        assertEquals("NONE", list.get(0).getReviewStatus());
        assertEquals(0, list.get(0).getTabSwitchCount());

        var timeline = service.getAttemptTimeline(instructor, 100);
        assertNull(timeline.getStudentId());
        assertEquals("NONE", timeline.getReviewStatus());

        // Non-null student & reviewStatus
        attempt.setStudent(student);
        attempt.setReviewStatus(ExamAttemptReviewStatus.CLEARED);
        attempt.setTabSwitchCount(1);
        attempt.setFullscreenExitCount(2);
        assertEquals(1, service.getExamAttemptMonitoringList(instructor, 20, false).size());
        assertNotNull(service.getAttemptTimeline(instructor, 100));
    }

    @Test
    void recordMonitoringEvent_allNullAndThresholdBranches() {
        // currentUser == null -> AccessDeniedException
        RecordMonitoringEventRequest req = new RecordMonitoringEventRequest();
        req.setEventType(MonitoringEventType.TAB_SWITCH);
        assertThrows(AccessDeniedException.class, () -> service.recordMonitoringEvent(null, 100, req));

        // Admin can record even when attempt.student == null
        ExamMonitoringConfig cfg = new ExamMonitoringConfig();
        cfg.setTabSwitchDetection(true);
        cfg.setTabSwitchLimit(null); // null limit
        cfg.setRequireFullscreen(true);
        cfg.setFullscreenExitLimit(null); // null limit
        when(monitoringConfigRepository.findByExamId(20)).thenReturn(Optional.of(cfg));

        req.setSeverity(MonitoringSeverity.HIGH);
        req.setEventTimestamp(LocalDateTime.now());
        assertNotNull(service.recordMonitoringEvent(admin, 100, req));

        // Config with limits not breached, tabSwitchDetection=false, requireFullscreen=false
        cfg.setTabSwitchDetection(false);
        cfg.setRequireFullscreen(false);
        attempt.setTabSwitchCount(0);
        attempt.setFullscreenExitCount(0);
        req.setEventType(MonitoringEventType.FULLSCREEN_EXIT);
        req.setSeverity(MonitoringSeverity.LOW);
        assertNotNull(service.recordMonitoringEvent(admin, 100, req));

        // Config with limits breached for fullscreen
        cfg.setRequireFullscreen(true);
        cfg.setFullscreenExitLimit(1);
        attempt.setReviewStatus(ExamAttemptReviewStatus.NONE);
        assertNotNull(service.recordMonitoringEvent(admin, 100, req));
    }

    @Test
    void calculateIsFlagged_remainingBranches() {
        attempt.setReviewStatus(ExamAttemptReviewStatus.NONE);
        attempt.setTabSwitchCount(0);
        attempt.setFullscreenExitCount(1);
        assertTrue(service.calculateIsFlagged(attempt, List.of()));

        attempt.setFullscreenExitCount(0);
        attempt.setMonitoringFlags("   ");
        assertFalse(service.calculateIsFlagged(attempt, null));

        ExamMonitoringEvent crit = new ExamMonitoringEvent();
        crit.setSeverity(MonitoringSeverity.CRITICAL);
        assertTrue(service.calculateIsFlagged(attempt, List.of(crit)));
    }
}
