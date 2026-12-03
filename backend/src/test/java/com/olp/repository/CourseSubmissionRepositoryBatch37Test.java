package com.olp.repository;

import com.olp.entity.CourseSubmission;
import org.junit.jupiter.api.Test;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CourseSubmissionRepositoryBatch37Test {
    private CourseSubmissionRepository repository(CourseSubmissionRepository delegate) {
        return (CourseSubmissionRepository) Proxy.newProxyInstance(
                CourseSubmissionRepository.class.getClassLoader(),
                new Class<?>[]{CourseSubmissionRepository.class},
                (proxy, method, args) -> method.isDefault()
                        ? InvocationHandler.invokeDefault(proxy, method, args)
                        : method.invoke(delegate, args)
        );
    }
    @Test void returnsFirstOrderedSubmission() {
        CourseSubmissionRepository delegate = mock(CourseSubmissionRepository.class);
        CourseSubmissionRepository repo = repository(delegate);
        CourseSubmission latest = mock(CourseSubmission.class);
        CourseSubmission older = mock(CourseSubmission.class);
        when(delegate.findByCourseIdOrderBySubmittedAtDesc(7)).thenReturn(List.of(latest, older));
        assertSame(latest, repo.findLatestByCourseId(7).orElseThrow());
        verify(delegate).findByCourseIdOrderBySubmittedAtDesc(7);
    }
    @Test void emptyListReturnsEmpty() {
        CourseSubmissionRepository delegate = mock(CourseSubmissionRepository.class);
        CourseSubmissionRepository repo = repository(delegate);
        when(delegate.findByCourseIdOrderBySubmittedAtDesc(7)).thenReturn(List.of());
        assertTrue(repo.findLatestByCourseId(7).isEmpty());
    }
    @Test void nullListReturnsEmpty() {
        CourseSubmissionRepository delegate = mock(CourseSubmissionRepository.class);
        CourseSubmissionRepository repo = repository(delegate);
        when(delegate.findByCourseIdOrderBySubmittedAtDesc(7)).thenReturn(null);
        assertTrue(repo.findLatestByCourseId(7).isEmpty());
    }
}
