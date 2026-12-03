package com.olp.repository;

import com.olp.entity.CourseSubmission;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CourseSubmissionRepositoryBatch37Test {
    private CourseSubmissionRepository repository() {
        return mock(CourseSubmissionRepository.class, CALLS_REAL_METHODS);
    }
    @Test void returnsFirstOrderedSubmission() {
        CourseSubmissionRepository repo = repository();
        CourseSubmission latest = mock(CourseSubmission.class);
        CourseSubmission older = mock(CourseSubmission.class);
        doReturn(List.of(latest, older)).when(repo).findByCourseIdOrderBySubmittedAtDesc(7);
        assertSame(latest, repo.findLatestByCourseId(7).orElseThrow());
        verify(repo).findByCourseIdOrderBySubmittedAtDesc(7);
    }
    @Test void emptyListReturnsEmpty() {
        CourseSubmissionRepository repo = repository();
        doReturn(List.of()).when(repo).findByCourseIdOrderBySubmittedAtDesc(7);
        assertTrue(repo.findLatestByCourseId(7).isEmpty());
    }
    @Test void nullListReturnsEmpty() {
        CourseSubmissionRepository repo = repository();
        doReturn(null).when(repo).findByCourseIdOrderBySubmittedAtDesc(7);
        assertTrue(repo.findLatestByCourseId(7).isEmpty());
    }
}
