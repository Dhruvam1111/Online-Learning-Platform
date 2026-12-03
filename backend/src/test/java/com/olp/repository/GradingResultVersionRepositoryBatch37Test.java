package com.olp.repository;

import com.olp.entity.GradingResultVersion;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GradingResultVersionRepositoryBatch37Test {
    @Test void latestIsFirstOrderedVersion() {
        GradingResultVersionRepository repo = mock(GradingResultVersionRepository.class, CALLS_REAL_METHODS);
        GradingResultVersion latest = mock(GradingResultVersion.class);
        GradingResultVersion older = mock(GradingResultVersion.class);
        doReturn(List.of(latest, older)).when(repo).findTopByAnswerId(9);
        assertSame(latest, repo.findLatestByAnswerId(9).orElseThrow());
        verify(repo).findTopByAnswerId(9);
    }
    @Test void emptyVersionsReturnEmpty() {
        GradingResultVersionRepository repo = mock(GradingResultVersionRepository.class, CALLS_REAL_METHODS);
        doReturn(List.of()).when(repo).findTopByAnswerId(9);
        assertTrue(repo.findLatestByAnswerId(9).isEmpty());
    }
}
