package com.olp.repository;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EnrollmentCheckRepositoryBatch37Test {
    private static final String SQL = "SELECT COUNT(*) FROM enrollments WHERE student_id = ? AND course_id = ?";
    @ParameterizedTest
    @ValueSource(ints = {1, 2})
    void positiveCountMeansEnrolled(int count) {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.queryForObject(SQL, Integer.class, 7, 8)).thenReturn(count);
        assertTrue(new EnrollmentCheckRepository(jdbc).isStudentEnrolled(7, 8));
        verify(jdbc).queryForObject(SQL, Integer.class, 7, 8);
    }
    @Test void zeroCountMeansNotEnrolled() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.queryForObject(SQL, Integer.class, 7, 8)).thenReturn(0);
        assertFalse(new EnrollmentCheckRepository(jdbc).isStudentEnrolled(7, 8));
    }
    @Test void nullCountMeansNotEnrolled() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.queryForObject(SQL, Integer.class, 7, 8)).thenReturn((Integer) null);
        assertFalse(new EnrollmentCheckRepository(jdbc).isStudentEnrolled(7, 8));
    }
}
