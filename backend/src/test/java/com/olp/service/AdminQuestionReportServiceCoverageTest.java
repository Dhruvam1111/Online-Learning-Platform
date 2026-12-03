package com.olp.service;

import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.exception.ResourceNotFoundException;
import com.olp.repository.ReportedQuestionRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AdminQuestionReportServiceCoverageTest {

    private final ReportedQuestionRepository repo = mock(ReportedQuestionRepository.class);
    private final ReportedQuestionAlertService alertSvc = mock(ReportedQuestionAlertService.class);
    private final ReportedQuestionReviewService reviewSvc = mock(ReportedQuestionReviewService.class);
    private final QuestionCorrectionService corrSvc = mock(QuestionCorrectionService.class);
    private final AdminAuditService auditSvc = mock(AdminAuditService.class);
    private final NotificationService notifSvc = mock(NotificationService.class);
    private final User admin = new User();

    @Test
    void getEscalatedReportsAndSlaCheckWithAndWithoutAudit() {
        AdminQuestionReportService withAudit = new AdminQuestionReportService(repo, alertSvc, reviewSvc, corrSvc, auditSvc, notifSvc);
        AdminQuestionReportService noAudit = new AdminQuestionReportService(repo, alertSvc, reviewSvc, corrSvc, null, null);

        when(reviewSvc.getReportedQuestions(admin, 1, null, null, ReportedQuestionStatus.ESCALATED)).thenReturn(List.of());
        when(reviewSvc.getReportedQuestions(admin, 1, null, null, ReportedQuestionStatus.PENDING)).thenReturn(List.of());
        assertTrue(withAudit.getEscalatedReports(admin, 1, null).isEmpty());
        assertTrue(withAudit.getEscalatedReports(admin, 1, ReportedQuestionStatus.PENDING).isEmpty());

        when(alertSvc.escalateUnresolvedReports()).thenReturn(2);
        Map<String, Object> res1 = withAudit.runSlaEscalationCheck(admin);
        assertEquals(2, res1.get("escalatedCount"));
        verify(auditSvc).recordLog(eq(admin), eq("QUESTION_REPORT_SLA_CHECK"), anyString(), anyString(), anyString(), anyString(), isNull(), eq("2"), isNull());

        Map<String, Object> res2 = noAudit.runSlaEscalationCheck(admin);
        assertEquals(2, res2.get("escalatedCount"));
    }

    @Test
    void overrideAndFinalizeValidationAndNotFound() {
        AdminQuestionReportService svc = new AdminQuestionReportService(repo, alertSvc, reviewSvc, corrSvc, auditSvc, notifSvc);

        assertThrows(IllegalArgumentException.class, () -> svc.overrideAndFinalize(admin, 1, null));
        AdminQuestionReportOverrideRequest noAction = new AdminQuestionReportOverrideRequest();
        assertThrows(IllegalArgumentException.class, () -> svc.overrideAndFinalize(admin, 1, noAction));

        AdminQuestionReportOverrideRequest nullComment = new AdminQuestionReportOverrideRequest();
        nullComment.setAction(ReportedQuestionReviewAction.DISMISS);
        assertThrows(IllegalArgumentException.class, () -> svc.overrideAndFinalize(admin, 1, nullComment));

        AdminQuestionReportOverrideRequest blankComment = new AdminQuestionReportOverrideRequest();
        blankComment.setAction(ReportedQuestionReviewAction.DISMISS);
        blankComment.setComment("   ");
        assertThrows(IllegalArgumentException.class, () -> svc.overrideAndFinalize(admin, 1, blankComment));

        AdminQuestionReportOverrideRequest valid = new AdminQuestionReportOverrideRequest();
        valid.setAction(ReportedQuestionReviewAction.DISMISS);
        valid.setComment("valid reason");
        when(repo.findById(99)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> svc.overrideAndFinalize(admin, 99, valid));
    }

    @Test
    void overrideAndFinalizeCoversRegradeAuditAndNotificationBranches() {
        AdminQuestionReportService withAll = new AdminQuestionReportService(repo, alertSvc, reviewSvc, corrSvc, auditSvc, notifSvc);
        AdminQuestionReportService noOptionals = new AdminQuestionReportService(repo, alertSvc, reviewSvc, corrSvc, null, null);

        ReportedQuestion rqNullFields = new ReportedQuestion();
        rqNullFields.setStatus(null);
        rqNullFields.setCourse(null);
        when(repo.findById(1)).thenReturn(Optional.of(rqNullFields));

        ReportedQuestionDetailResponse detailNullStatus = mock(ReportedQuestionDetailResponse.class);
        when(detailNullStatus.getStatus()).thenReturn(null);
        when(reviewSvc.reviewReportedQuestion(eq(admin), eq(1), any())).thenReturn(detailNullStatus);

        // 1) applyRegrade = true, action = DISMISS (skips correction), course == null, detail.status == null, rq.status == null
        AdminQuestionReportOverrideRequest dismissReq = new AdminQuestionReportOverrideRequest();
        dismissReq.setAction(ReportedQuestionReviewAction.DISMISS);
        dismissReq.setComment("dismissed");
        dismissReq.setApplyRegrade(true);
        assertNotNull(withAll.overrideAndFinalize(admin, 1, dismissReq));
        verifyNoInteractions(corrSvc);

        // 2) course != null but instructor == null, applyRegrade = false
        Course courseNoInst = new Course();
        courseNoInst.setInstructor(null);
        rqNullFields.setCourse(courseNoInst);
        rqNullFields.setStatus(ReportedQuestionStatus.ESCALATED);
        ReportedQuestionDetailResponse detailResolved = mock(ReportedQuestionDetailResponse.class);
        when(detailResolved.getStatus()).thenReturn(ReportedQuestionStatus.RESOLVED_CORRECTED);
        when(reviewSvc.reviewReportedQuestion(eq(admin), eq(1), any())).thenReturn(detailResolved);

        AdminQuestionReportOverrideRequest noRegradeReq = new AdminQuestionReportOverrideRequest();
        noRegradeReq.setAction(ReportedQuestionReviewAction.CORRECT);
        noRegradeReq.setComment("no regrade");
        noRegradeReq.setApplyRegrade(false);
        assertNotNull(withAll.overrideAndFinalize(admin, 1, noRegradeReq));
        verifyNoInteractions(notifSvc);

        // 3) course != null, instructor != null, applyRegrade = true, action != DISMISS
        User instructor = new User();
        courseNoInst.setInstructor(instructor);
        AdminQuestionReportOverrideRequest regradeReq = new AdminQuestionReportOverrideRequest();
        regradeReq.setAction(ReportedQuestionReviewAction.CORRECT);
        regradeReq.setComment("regraded");
        regradeReq.setApplyRegrade(true);
        when(corrSvc.applyCorrection(eq(admin), eq(1), any())).thenReturn(mock(ApplyQuestionCorrectionResponse.class));
        assertNotNull(withAll.overrideAndFinalize(admin, 1, regradeReq));
        verify(corrSvc).applyCorrection(eq(admin), eq(1), any());
        verify(notifSvc).notify(eq(instructor), eq("QUESTION_REPORT_ADMIN_OVERRIDE"), any(NotificationPayload.class));

        // 4) noOptionals (adminAuditService == null, notificationService == null)
        assertNotNull(noOptionals.overrideAndFinalize(admin, 1, regradeReq));
    }
}
