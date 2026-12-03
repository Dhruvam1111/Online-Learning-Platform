package com.olp.service;

import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.exception.ResourceNotFoundException;
import com.olp.repository.*;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AdminExamServiceCoverageTest {

    private final ExamRepository examRepo = mock(ExamRepository.class);
    private final ExamAttemptRepository attemptRepo = mock(ExamAttemptRepository.class);
    private final ExamAttemptReviewHistoryRepository historyRepo = mock(ExamAttemptReviewHistoryRepository.class);
    private final ExamMonitoringLogService monitoringSvc = mock(ExamMonitoringLogService.class);
    private final ExamAttemptReviewService reviewSvc = mock(ExamAttemptReviewService.class);
    private final AdminAuditService auditSvc = mock(AdminAuditService.class);
    private final NotificationService notifSvc = mock(NotificationService.class);
    private final User admin = new User();

    private AdminExamService fullService() {
        return new AdminExamService(examRepo, attemptRepo, historyRepo, monitoringSvc, reviewSvc, auditSvc, notifSvc);
    }

    private AdminExamService minimalService() {
        return new AdminExamService(examRepo, attemptRepo, historyRepo, null, null, null, null);
    }

    @Test
    void schedulesMonitoringTimelineAndIncidents() {
        AdminExamService full = fullService();
        AdminExamService min = minimalService();

        Course c1 = new Course();
        c1.setId(1);
        c1.setTitle("Java");
        Course cDeleted = new Course();
        cDeleted.setId(2);
        cDeleted.setDeleted(true);

        Exam e1 = new Exam();
        e1.setId(10);
        e1.setTitle("Midterm");
        e1.setCourse(c1);
        e1.setStatus("SCHEDULED");
        Exam eNoCourse = new Exam();
        eNoCourse.setId(11);
        Exam eDeletedCourse = new Exam();
        eDeletedCourse.setId(12);
        eDeletedCourse.setCourse(cDeleted);

        when(examRepo.findAll()).thenReturn(List.of(e1, eNoCourse, eDeletedCourse));
        when(attemptRepo.findByExamId(10)).thenReturn(List.of());

        assertEquals(1, full.getExamSchedules(null, null).size());
        assertEquals(1, full.getExamSchedules(1, "scheduled").size());
        assertEquals(0, full.getExamSchedules(99, " ").size());

        assertThrows(IllegalStateException.class, () -> min.getExamMonitoringLogs(admin, 10, true));
        assertThrows(IllegalStateException.class, () -> min.getAttemptTimeline(admin, 20));
        assertThrows(IllegalStateException.class, () -> min.getFlaggedIncidents(admin, 1, 10, null));

        when(monitoringSvc.getExamAttemptMonitoringList(admin, 10, true)).thenReturn(List.of());
        when(monitoringSvc.getAttemptTimeline(admin, 20)).thenReturn(null);
        when(reviewSvc.getFlaggedAttempts(admin, 1, 10, ExamAttemptReviewStatus.NONE)).thenReturn(List.of());

        assertTrue(full.getExamMonitoringLogs(admin, 10, true).isEmpty());
        assertNull(full.getAttemptTimeline(admin, 20));
        assertTrue(full.getFlaggedIncidents(admin, 1, 10, ExamAttemptReviewStatus.NONE).isEmpty());
    }

    @Test
    void invalidateExamAttemptCoversValidationAndNullFields() {
        AdminExamService full = fullService();
        AdminExamService min = minimalService();
        admin.setId(1);
        admin.setName("Admin");

        assertThrows(IllegalArgumentException.class, () -> full.invalidateExamAttempt(admin, 1, null));
        AdminInvalidateAttemptRequest blankReason = new AdminInvalidateAttemptRequest();
        blankReason.setReason("  ");
        assertThrows(IllegalArgumentException.class, () -> full.invalidateExamAttempt(admin, 1, blankReason));

        AdminInvalidateAttemptRequest valid = new AdminInvalidateAttemptRequest();
        valid.setReason("Cheating");
        when(examAttemptRepositoryFind(99)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> full.invalidateExamAttempt(admin, 99, valid));

        ExamAttempt already = new ExamAttempt();
        already.setReviewStatus(ExamAttemptReviewStatus.INVALIDATED);
        when(attemptRepo.findById(2)).thenReturn(Optional.of(already));
        assertThrows(IllegalArgumentException.class, () -> full.invalidateExamAttempt(admin, 2, valid));

        ExamAttempt attempt = new ExamAttempt();
        attempt.setId(3);
        attempt.setReviewStatus(null);
        attempt.setStatus("SUBMITTED");
        attempt.setExam(null);
        attempt.setStudent(null);
        when(attemptRepo.findById(3)).thenReturn(Optional.of(attempt));
        when(attemptRepo.save(any())).thenAnswer(i -> i.getArgument(0));

        // Null exam, null student, blank notes, null admin
        valid.setNotes("  ");
        assertNotNull(full.invalidateExamAttempt(null, 3, valid));

        // Populated exam, course, student, notes, and minimal service
        attempt.setReviewStatus(ExamAttemptReviewStatus.NONE);
        attempt.setStatus("SUBMITTED");
        Course c = new Course();
        c.setId(5);
        Exam ex = new Exam();
        ex.setId(10);
        ex.setTitle("Final");
        ex.setCourse(c);
        User stu = new User();
        stu.setId(7);
        stu.setName("Stu");
        attempt.setExam(ex);
        attempt.setStudent(stu);
        valid.setNotes("Confirmed");
        assertNotNull(full.invalidateExamAttempt(admin, 3, valid));
        verify(notifSvc).notify(eq(stu), eq("EXAM_ATTEMPT_INVALIDATED"), any(NotificationPayload.class));

        attempt.setReviewStatus(ExamAttemptReviewStatus.NONE);
        attempt.setStatus("SUBMITTED");
        assertNotNull(min.invalidateExamAttempt(admin, 3, valid));
    }

    private Optional<ExamAttempt> examAttemptRepositoryFind(int id) {
        return attemptRepo.findById(id);
    }
}
