package com.olp.service;

import com.olp.entity.AiTokenUsage;
import com.olp.entity.AiUserApiKey;
import com.olp.entity.AiUserQuotaOverride;
import com.olp.entity.User;
import com.olp.repository.AiTokenUsageRepository;
import com.olp.repository.AiUserApiKeyRepository;
import com.olp.repository.AiUserQuotaOverrideRepository;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AiQuotaAndByokServiceCoverageTest {

    private final AiTokenUsageRepository usageRepo = mock(AiTokenUsageRepository.class);
    private final AiUserApiKeyRepository keyRepo = mock(AiUserApiKeyRepository.class);
    private final AiUserQuotaOverrideRepository overrideRepo = mock(AiUserQuotaOverrideRepository.class);
    private final AesGcmCryptoService crypto = new AesGcmCryptoService("test-byok-secret-key-for-unit-tests");
    private final AiQuotaAndByokService svc = new AiQuotaAndByokService(usageRepo, keyRepo, overrideRepo, crypto);

    @Test
    void resolveDailyQuotaCoversOverridesAndAllRoles() {
        assertEquals(50_000L, svc.resolveDailyQuota(null));

        User noId = new User();
        noId.setRole(null);
        assertEquals(50_000L, svc.resolveDailyQuota(noId));

        User admin = new User();
        admin.setId(1);
        admin.setRole("ADMIN");
        when(overrideRepo.findById(1)).thenReturn(Optional.empty());
        assertEquals(500_000L, svc.resolveDailyQuota(admin));

        User inst = new User();
        inst.setId(2);
        inst.setRole("instructor");
        when(overrideRepo.findById(2)).thenReturn(Optional.empty());
        assertEquals(200_000L, svc.resolveDailyQuota(inst));

        AiUserQuotaOverride ov = new AiUserQuotaOverride();
        ov.setDailyTokenLimit(999L);
        when(overrideRepo.findById(2)).thenReturn(Optional.of(ov));
        assertEquals(999L, svc.resolveDailyQuota(inst));
    }

    @Test
    void authorizeAndResolveByokCoversByokQuotaOkAndExceeded() {
        User u = new User();
        u.setId(10);
        u.setRole("student");
        when(overrideRepo.findById(10)).thenReturn(Optional.empty());

        AiUserApiKey key = new AiUserApiKey();
        key.setEncryptedApiKey(crypto.encrypt("sk-12345678"));
        when(keyRepo.findByUserIdAndProvider(10, "gemini")).thenReturn(Optional.of(key));
        assertEquals(Optional.of("sk-12345678"), svc.authorizeAndResolveByok(u, null));

        when(keyRepo.findByUserIdAndProvider(10, "openai")).thenReturn(Optional.empty());
        when(usageRepo.sumPlatformTokensSince(eq(10), any())).thenReturn(100L);
        assertEquals(Optional.empty(), svc.authorizeAndResolveByok(u, " OpenAI "));

        when(usageRepo.sumPlatformTokensSince(eq(10), any())).thenReturn(50_000L);
        assertThrows(ResponseStatusException.class, () -> svc.authorizeAndResolveByok(u, "openai"));
    }

    @Test
    void recordUsageSummaryByokCrudAndQuotaOverride() {
        User u = new User();
        u.setId(10);
        u.setRole("student");
        when(overrideRepo.findById(10)).thenReturn(Optional.empty());

        svc.recordUsage(10, null, "  ", -5, -1, true);
        svc.recordUsage(10, "RAG", "gemini", 10, 20, false);
        verify(usageRepo, times(2)).save(any(AiTokenUsage.class));

        when(usageRepo.sumPlatformTokensSince(eq(10), any())).thenReturn(100L);
        when(usageRepo.sumAllTokensSince(eq(10), any())).thenReturn(200L);
        Map<String, Object> summary = svc.getUsageSummary(u);
        assertEquals(49_900L, summary.get("remainingPlatformTokens"));

        assertThrows(IllegalArgumentException.class, () -> svc.saveByokKey(u, "gemini", null));
        assertThrows(IllegalArgumentException.class, () -> svc.saveByokKey(u, "gemini", "short"));

        when(keyRepo.findByUserIdAndProvider(10, "gemini")).thenReturn(Optional.empty());
        Map<String, Object> saved = svc.saveByokKey(u, "gemini", "  sk-abcdefgh  ");
        assertEquals("****efgh", saved.get("maskedKey"));

        AiUserApiKey stored = new AiUserApiKey();
        stored.setProvider("gemini");
        stored.setKeyLastFour("efgh");
        stored.setUpdatedAt(LocalDateTime.now());
        when(keyRepo.findByUserId(10)).thenReturn(List.of(stored));
        assertEquals(1, svc.listByokKeys(u).size());

        svc.deleteByokKey(u, "gemini");
        verify(keyRepo).deleteByUserIdAndProvider(10, "gemini");

        assertThrows(IllegalArgumentException.class, () -> svc.setQuotaOverride(u, 10, -1));
        when(overrideRepo.findById(10)).thenReturn(Optional.empty());
        Map<String, Object> ovRes = svc.setQuotaOverride(u, 10, 1000L);
        assertEquals("UPDATED", ovRes.get("status"));
    }
}
