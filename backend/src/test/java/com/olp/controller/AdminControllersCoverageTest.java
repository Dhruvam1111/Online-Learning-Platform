package com.olp.controller;

import com.olp.dto.*;
import com.olp.dto.PaymentSimulationDtos.*;
import com.olp.entity.ExamAttemptReviewStatus;
import com.olp.entity.ReportedQuestionStatus;
import com.olp.entity.User;
import com.olp.service.*;
import com.olp.service.AdminReportService.GeneratedReport;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminControllersCoverageTest {

    private final User admin = new User();

    @Test
    void adminCommunicationControllerCoversAllEndpoints() {
        AdminCommunicationService svc = mock(AdminCommunicationService.class);
        AdminCommunicationController ctrl = new AdminCommunicationController(svc);

        when(svc.listTemplates()).thenReturn(List.of());
        when(svc.getTemplate("welcome")).thenReturn(null);
        when(svc.upsertTemplate(eq(admin), eq("welcome"), any())).thenReturn(null);
        when(svc.renderTemplatePreview(eq("welcome"), any())).thenReturn(Map.of("subject", "Hi"));
        when(svc.listAnnouncements()).thenReturn(List.of());
        when(svc.broadcastAnnouncement(eq(admin), any())).thenReturn(null);

        assertEquals(HttpStatus.OK, ctrl.listTemplates().getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.getTemplate("welcome").getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.upsertTemplate(admin, "welcome", new NotificationTemplateRequest()).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.previewTemplate("welcome", Map.of("name", "A")).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.listAnnouncements().getStatusCode());
        assertEquals(HttpStatus.CREATED, ctrl.broadcastAnnouncement(admin, new PlatformAnnouncementRequest()).getStatusCode());
    }

    @Test
    void adminExamControllerCoversAllEndpoints() {
        AdminExamService svc = mock(AdminExamService.class);
        AdminExamController ctrl = new AdminExamController(svc);

        when(svc.getExamSchedules(1, "ACTIVE")).thenReturn(List.of());
        when(svc.getExamMonitoringLogs(admin, 2, true)).thenReturn(List.of());
        when(svc.getAttemptTimeline(admin, 3)).thenReturn(null);
        when(svc.getFlaggedIncidents(admin, 1, 2, null)).thenReturn(List.of());
        when(svc.invalidateExamAttempt(eq(admin), eq(3), any())).thenReturn(null);

        assertEquals(HttpStatus.OK, ctrl.getExamSchedules(1, "ACTIVE").getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.getExamMonitoringLogs(admin, 2, true).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.getAttemptTimeline(admin, 3).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.getFlaggedIncidents(admin, 1, 2, null).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.invalidateExamAttempt(admin, 3, new AdminInvalidateAttemptRequest()).getStatusCode());
    }

    @Test
    void adminFinanceControllerCoversAllEndpointsAndBranches() {
        AdminFinanceService svc = mock(AdminFinanceService.class);
        AdminFinanceController ctrl = new AdminFinanceController(svc);

        when(svc.getAllTransactions("PAYMENT", "SUCCESS", "abc")).thenReturn(List.of());
        when(svc.getExceptionalRefundQueue(admin, "pending", "", 0, 20)).thenReturn(null);
        when(svc.decideExceptionalRefund(admin, "r1", "APPROVE", "ok", new BigDecimal("50.00"))).thenReturn(Map.of("ok", true));
        when(svc.decideExceptionalRefund(admin, "r1", "REJECT", "no", null)).thenReturn(Map.of("ok", true));
        when(svc.getPricingPolicy()).thenReturn(Map.of("fee", 10));
        when(svc.updatePricingPolicy(eq(admin), any())).thenReturn(Map.of("updated", true));
        when(svc.settlePayout(admin, 5)).thenReturn(Map.of("status", "settled"));
        when(svc.haltPayout(admin, 5, "dispute")).thenReturn(Map.of("status", "halted"));
        when(svc.haltPayout(admin, 5, null)).thenReturn(Map.of("status", "halted"));
        when(svc.unhaltPayout(admin, 5, "resolved")).thenReturn(Map.of("status", "unhalted"));
        when(svc.unhaltPayout(admin, 5, null)).thenReturn(Map.of("status", "unhalted"));

        assertEquals(HttpStatus.OK, ctrl.getAllTransactions("PAYMENT", "SUCCESS", "abc").getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.getExceptionalRefundQueue(admin, "pending", "", 0, 20).getStatusCode());

        assertThrows(IllegalArgumentException.class, () -> ctrl.decideExceptionalRefund(admin, "r1", null));
        assertEquals(HttpStatus.OK, ctrl.decideExceptionalRefund(admin, "r1",
                Map.of("decision", "APPROVE", "reason", "ok", "approvedAmount", " 50.00 ")).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.decideExceptionalRefund(admin, "r1",
                Map.of("decision", "REJECT", "reason", "no", "approvedAmount", "  ")).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.decideExceptionalRefund(admin, "r1",
                Map.of("decision", "REJECT", "reason", "no")).getStatusCode());

        assertEquals(HttpStatus.OK, ctrl.getPricingPolicy().getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.updatePricingPolicy(admin, new PaymentPolicyUpdateRequest(BigDecimal.TEN, BigDecimal.ONE, BigDecimal.ZERO)).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.settlePayout(admin, 5).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.haltPayout(admin, 5, Map.of("reason", "dispute")).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.haltPayout(admin, 5, null).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.unhaltPayout(admin, 5, Map.of("reason", "resolved")).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.unhaltPayout(admin, 5, null).getStatusCode());
    }

    @Test
    void adminModerationControllerCoversAllEndpoints() {
        AdminModerationService svc = mock(AdminModerationService.class);
        AdminModerationController ctrl = new AdminModerationController(svc);

        when(svc.reportContent(eq(admin), any())).thenReturn(null);
        when(svc.getModerationQueue("OPEN", "COURSE", "HIGH")).thenReturn(List.of());
        when(svc.getReportDetails(10)).thenReturn(null);
        when(svc.moderateContent(eq(admin), eq(10), any())).thenReturn(null);

        assertEquals(HttpStatus.CREATED, ctrl.reportContent(admin, new ContentReportRequest()).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.getModerationQueue("OPEN", "COURSE", "HIGH").getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.getReportDetails(10).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.moderateContent(admin, 10, new ModerationActionRequest()).getStatusCode());
    }

    @Test
    void adminPlatformConfigControllerCoversAllEndpoints() {
        AdminPlatformConfigService svc = mock(AdminPlatformConfigService.class);
        AdminPlatformConfigController ctrl = new AdminPlatformConfigController(svc);

        when(svc.getPlatformSettings()).thenReturn(null);
        when(svc.updatePlatformSettings(eq(admin), any())).thenReturn(null);
        when(svc.listIntegrations()).thenReturn(List.of());
        when(svc.upsertIntegration(eq(admin), eq("STRIPE"), any())).thenReturn(null);
        when(svc.checkIntegrationHealth(admin, "STRIPE")).thenReturn(null);
        when(svc.getPrivacyCompliance()).thenReturn(null);
        when(svc.updatePrivacyCompliance(eq(admin), any())).thenReturn(null);
        when(svc.exportUserData(admin, 7)).thenReturn(null);
        when(svc.anonymizeUserForCompliance(admin, 7)).thenReturn(new ApiResponse(true, "done"));

        assertEquals(HttpStatus.OK, ctrl.getPlatformSettings().getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.updatePlatformSettings(admin, new PlatformSettingsUpdateRequest()).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.listIntegrations().getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.upsertIntegration(admin, "STRIPE", new IntegrationConfigRequest()).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.checkIntegrationHealth(admin, "STRIPE").getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.getPrivacyCompliance().getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.updatePrivacyCompliance(admin, new PrivacyComplianceRequest()).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.exportUserData(admin, 7).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.anonymizeUserForCompliance(admin, 7).getStatusCode());
    }

    @Test
    void adminQuestionReportControllerCoversAllEndpoints() {
        AdminQuestionReportService svc = mock(AdminQuestionReportService.class);
        AdminQuestionReportController ctrl = new AdminQuestionReportController(svc);

        when(svc.getEscalatedReports(admin, 1, ReportedQuestionStatus.ESCALATED)).thenReturn(List.of());
        when(svc.runSlaEscalationCheck(admin)).thenReturn(Map.of("escalated", 0));
        when(svc.overrideAndFinalize(eq(admin), eq(9), any())).thenReturn(null);

        assertEquals(HttpStatus.OK, ctrl.getEscalatedReports(admin, 1, ReportedQuestionStatus.ESCALATED).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.runSlaEscalationCheck(admin).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.overrideAndFinalize(admin, 9, new AdminQuestionReportOverrideRequest()).getStatusCode());
    }

    @Test
    void adminReportControllerCoversAllEndpoints() {
        AdminReportService svc = mock(AdminReportService.class);
        AdminReportController ctrl = new AdminReportController(svc);

        GeneratedReport report = new GeneratedReport("a,b\n".getBytes(), "text/csv", "report.csv");
        when(svc.exportPlatformReport(admin, "CSV")).thenReturn(report);

        ResponseEntity<byte[]> resp = ctrl.exportPlatformReport(admin, "CSV");
        assertEquals(HttpStatus.OK, resp.getStatusCode());
        assertArrayEquals("a,b\n".getBytes(), resp.getBody());
    }

    @Test
    void adminRoleControllerCoversAllEndpoints() {
        AdminRoleService svc = mock(AdminRoleService.class);
        AdminRoleController ctrl = new AdminRoleController(svc);

        when(svc.listAvailablePermissions()).thenReturn(List.of("MANAGE_FINANCE"));
        when(svc.listAdminUsers()).thenReturn(List.of());
        when(svc.getUserRoleDetails(4)).thenReturn(null);
        when(svc.assignOrUpdateRole(eq(admin), eq(4), any())).thenReturn(null);
        when(svc.revokeAdminRole(admin, 4, "student")).thenReturn(null);

        assertEquals(HttpStatus.OK, ctrl.listAvailablePermissions().getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.listAdminUsers().getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.getUserRoleDetails(4).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.assignOrUpdateRole(admin, 4, new AssignAdminRoleRequest()).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.revokeAdminRole(admin, 4, "student").getStatusCode());
    }
}
