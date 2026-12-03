package com.olp.repository;

import com.olp.entity.GradingResultVersion;
import org.junit.jupiter.api.Test;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GradingResultVersionRepositoryBatch37Test {
    private GradingResultVersionRepository repository(GradingResultVersionRepository delegate) {
        return (GradingResultVersionRepository) Proxy.newProxyInstance(
                GradingResultVersionRepository.class.getClassLoader(),
                new Class<?>[]{GradingResultVersionRepository.class},
                (proxy, method, args) -> method.isDefault()
                        ? InvocationHandler.invokeDefault(proxy, method, args)
                        : method.invoke(delegate, args)
        );
    }
    @Test void latestIsFirstOrderedVersion() {
        GradingResultVersionRepository delegate = mock(GradingResultVersionRepository.class);
        GradingResultVersionRepository repo = repository(delegate);
        GradingResultVersion latest = mock(GradingResultVersion.class);
        GradingResultVersion older = mock(GradingResultVersion.class);
        when(delegate.findTopByAnswerId(9)).thenReturn(List.of(latest, older));
        assertSame(latest, repo.findLatestByAnswerId(9).orElseThrow());
        verify(delegate).findTopByAnswerId(9);
    }
    @Test void emptyVersionsReturnEmpty() {
        GradingResultVersionRepository delegate = mock(GradingResultVersionRepository.class);
        GradingResultVersionRepository repo = repository(delegate);
        when(delegate.findTopByAnswerId(9)).thenReturn(List.of());
        assertTrue(repo.findLatestByAnswerId(9).isEmpty());
    }
}
