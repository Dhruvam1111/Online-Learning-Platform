package com.olp.service;

import com.olp.dto.*;
import com.olp.entity.IntegrationConfig;
import com.olp.entity.PlatformSetting;
import com.olp.entity.User;
import com.olp.exception.ResourceNotFoundException;
import com.olp.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AdminPlatformConfigServiceCoverageTest {

    private final PlatformSettingRepository settingRepo = mock(PlatformSettingRepository.class);
    private final IntegrationConfigRepository integrationRepo = mock(IntegrationConfigRepository.class);
    private final UserRepository userRepo = mock(UserRepository.class);
    private final EnrollmentRepository enrollmentRepo = mock(EnrollmentRepository.class);
    private final PaymentRepository paymentRepo = mock(PaymentRepository.class);
    private final AdminService adminService = mock(AdminService.class);
    private final AdminAuditService auditService = mock(AdminAuditService.class);
    private final User actor = new User();

    private AdminPlatformConfigService fullService() {
        return new AdminPlatformConfigService(settingRepo, integrationRepo, userRepo,
                enrollmentRepo, paymentRepo, adminService, auditService);
    }

    private AdminPlatformConfigService minimalService() {
        return new AdminPlatformConfigService(settingRepo, integrationRepo, userRepo,
                null, null, null, null);
    }

    @Test
    void platformSettingsGetAndUpdateAllBranches() {
        AdminPlatformConfigService svc = fullService();
        AdminPlatformConfigService min = minimalService();

        PlatformSetting s1 = new PlatformSetting("certificate.template", "MODERN", "PLATFORM", "d", actor);
        ReflectionTestUtils.setField(s1, "updatedAt", LocalDateTime.of(2026, 12, 1, 10, 0));
        PlatformSetting s2 = new PlatformSetting("custom.key", "val", "PLATFORM", null, actor);
        ReflectionTestUtils.setField(s2, "updatedAt", LocalDateTime.of(2026, 12, 2, 10, 0));
        PlatformSetting s3 = new PlatformSetting("custom.null", "x", "PLATFORM", null, actor);
        when(settingRepo.findByCategoryOrderBySettingKeyAsc("PLATFORM")).thenReturn(List.of(s1, s2, s3));

        PlatformSettingsResponse resp = svc.getPlatformSettings();
        assertEquals("MODERN", resp.getCertificateTemplate());
        assertEquals(2, resp.getAdditionalSettings().size());

        assertThrows(IllegalArgumentException.class, () -> svc.updatePlatformSettings(actor, null));

        when(settingRepo.findBySettingKey(anyString())).thenReturn(Optional.empty());
        PlatformSettingsUpdateRequest req = new PlatformSettingsUpdateRequest();
        req.setCertificateTemplate(" CLASSIC ");
        req.setCertificateIssuerName(" OLP ");
        req.setAiAssistantEnabled(false);
        req.setGamificationEnabled(false);
        Map<String, String> extras = new HashMap<>();
        extras.put("valid.key", "v");
        extras.put("  ", "ignored");
        extras.put(null, "ignored");
        extras.put("null.val", null);
        req.setAdditionalSettings(extras);

        svc.updatePlatformSettings(actor, req);
        verify(auditService).recordLog(eq(actor), eq("PLATFORM_SETTINGS_UPDATED"), anyString(), anyString(), anyString(), anyString(), isNull(), isNull(), isNull());

        // Blank/null fields + null auditService
        PlatformSettingsUpdateRequest emptyReq = new PlatformSettingsUpdateRequest();
        emptyReq.setCertificateTemplate("  ");
        emptyReq.setCertificateIssuerName("  ");
        min.updatePlatformSettings(actor, emptyReq);
    }

    @Test
    void integrationsListUpsertAndHealthCheckAllBranches() {
        AdminPlatformConfigService svc = fullService();
        AdminPlatformConfigService min = minimalService();

        IntegrationConfig pg = new IntegrationConfig("PAYMENT_GATEWAY", "RAZORPAY", true, "https://pay.test", "****1234", "{}", "CONFIGURED", actor);
        when(integrationRepo.findAll()).thenReturn(List.of(pg));
        List<IntegrationConfigResponse> list = svc.listIntegrations();
        assertEquals(3, list.size());

        assertThrows(IllegalArgumentException.class, () -> svc.upsertIntegration(actor, null, new IntegrationConfigRequest()));
        assertThrows(IllegalArgumentException.class, () -> svc.upsertIntegration(actor, "  ", new IntegrationConfigRequest()));
        assertThrows(IllegalArgumentException.class, () -> svc.upsertIntegration(actor, "UNKNOWN", new IntegrationConfigRequest()));
        assertThrows(IllegalArgumentException.class, () -> svc.upsertIntegration(actor, "cdn-storage", null));

        IntegrationConfigRequest blankProv = new IntegrationConfigRequest();
        blankProv.setProviderName("  ");
        assertThrows(IllegalArgumentException.class, () -> svc.upsertIntegration(actor, "CDN_STORAGE", blankProv));

        IntegrationConfigRequest req = new IntegrationConfigRequest();
        req.setProviderName(" S3 ");
        req.setEnabled(false);
        req.setEndpointUrl(" https://cdn.test ");
        req.setConfigJson("{}");
        req.setApiKey("abcd");
        when(integrationRepo.findByIntegrationType("CDN_STORAGE")).thenReturn(Optional.empty());
        when(integrationRepo.save(any())).thenAnswer(i -> i.getArgument(0));
        IntegrationConfigResponse r1 = svc.upsertIntegration(actor, "cdn-storage", req);
        assertEquals("DISABLED", r1.getStatus());
        assertEquals("****", r1.getMaskedApiKey());

        // Existing integration, enabled=true, long apiKey, null optional fields
        IntegrationConfigRequest req2 = new IntegrationConfigRequest();
        req2.setProviderName("OpenAI");
        req2.setApiKey("sk-12345678");
        req2.setEnabled(true);
        when(integrationRepo.findByIntegrationType("AI_SERVICE")).thenReturn(Optional.of(pg));
        IntegrationConfigResponse r2 = min.upsertIntegration(actor, "AI_SERVICE", req2);
        assertEquals("****5678", r2.getMaskedApiKey());

        // Health checks: disabled, invalid endpoint, http://, https://, blank endpoint
        IntegrationConfig disabled = new IntegrationConfig("CDN_STORAGE", "S3", false, null, null, null, "DISABLED", actor);
        when(integrationRepo.findByIntegrationType("CDN_STORAGE")).thenReturn(Optional.of(disabled));
        assertEquals("DISABLED", svc.checkIntegrationHealth(actor, "CDN_STORAGE").getStatus());

        IntegrationConfig invalidUrl = new IntegrationConfig("CDN_STORAGE", "S3", true, "ftp://bad", null, null, "CONFIGURED", actor);
        when(integrationRepo.findByIntegrationType("CDN_STORAGE")).thenReturn(Optional.of(invalidUrl));
        assertEquals("INVALID_ENDPOINT", svc.checkIntegrationHealth(actor, "CDN_STORAGE").getStatus());

        IntegrationConfig httpUrl = new IntegrationConfig("CDN_STORAGE", "S3", true, "http://ok", null, null, "CONFIGURED", actor);
        when(integrationRepo.findByIntegrationType("CDN_STORAGE")).thenReturn(Optional.of(httpUrl));
        assertEquals("HEALTHY", svc.checkIntegrationHealth(actor, "CDN_STORAGE").getStatus());

        IntegrationConfig httpsUrl = new IntegrationConfig("CDN_STORAGE", "S3", true, "https://ok", null, null, "CONFIGURED", actor);
        when(integrationRepo.findByIntegrationType("CDN_STORAGE")).thenReturn(Optional.of(httpsUrl));
        assertEquals("HEALTHY", min.checkIntegrationHealth(actor, "CDN_STORAGE").getStatus());

        when(integrationRepo.findByIntegrationType("AI_SERVICE")).thenReturn(Optional.empty());
        assertEquals("HEALTHY", min.checkIntegrationHealth(actor, "AI_SERVICE").getStatus());
    }

    @Test
    void privacyComplianceExportAndAnonymizeAllBranches() {
        AdminPlatformConfigService svc = fullService();
        AdminPlatformConfigService min = minimalService();

        PlatformSetting ps1 = new PlatformSetting("retention.user_account_days", "30", "COMPLIANCE", null, actor);
        ReflectionTestUtils.setField(ps1, "updatedAt", LocalDateTime.of(2026, 12, 1, 10, 0));
        PlatformSetting ps2 = new PlatformSetting("retention.deleted_user_purge_days", "bad", "COMPLIANCE", null, actor);
        PlatformSetting ps3 = new PlatformSetting("retention.exam_monitoring_log_days", "-5", "COMPLIANCE", null, actor);
        PlatformSetting ps4 = new PlatformSetting("retention.audit_log_days", "  ", "COMPLIANCE", null, actor);
        when(settingRepo.findByCategoryOrderBySettingKeyAsc("COMPLIANCE")).thenReturn(List.of(ps1, ps2, ps3, ps4));

        PrivacyComplianceResponse pr = svc.getPrivacyCompliance();
        assertEquals(30, pr.getUserAccountRetentionDays());
        assertEquals(90, pr.getDeletedUserPurgeDays());
        assertEquals(365, pr.getExamMonitoringLogRetentionDays());
        assertEquals(730, pr.getAuditLogRetentionDays());

        assertThrows(IllegalArgumentException.class, () -> svc.updatePrivacyCompliance(actor, null));
        PrivacyComplianceRequest badDays = new PrivacyComplianceRequest();
        badDays.setUserAccountRetentionDays(0);
        assertThrows(IllegalArgumentException.class, () -> svc.updatePrivacyCompliance(actor, badDays));

        PrivacyComplianceRequest fullReq = new PrivacyComplianceRequest();
        fullReq.setUserAccountRetentionDays(100);
        fullReq.setDeletedUserPurgeDays(30);
        fullReq.setExamMonitoringLogRetentionDays(180);
        fullReq.setAuditLogRetentionDays(365);
        fullReq.setRequireExplicitConsent(false);
        fullReq.setAutoAnonymizeOnDelete(false);
        when(settingRepo.findBySettingKey(anyString())).thenReturn(Optional.empty());
        svc.updatePrivacyCompliance(actor, fullReq);
        min.updatePrivacyCompliance(actor, new PrivacyComplianceRequest());

        when(userRepo.findById(99)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> svc.exportUserData(actor, 99));

        User u = new User();
        u.setId(5);
        u.setName("Bob");
        when(userRepo.findById(5)).thenReturn(Optional.of(u));
        when(enrollmentRepo.findByStudentId(5)).thenReturn(List.of());
        when(paymentRepo.findByStudentIdOrderByCreatedAtDesc(5)).thenReturn(List.of());
        assertEquals(5, svc.exportUserData(actor, 5).getUserId());
        assertEquals(5, min.exportUserData(actor, 5).getUserId());

        assertThrows(IllegalStateException.class, () -> min.anonymizeUserForCompliance(actor, 5));
        assertTrue(svc.anonymizeUserForCompliance(actor, 5).isSuccess());
        verify(adminService).deleteUser(5);
    }
}
