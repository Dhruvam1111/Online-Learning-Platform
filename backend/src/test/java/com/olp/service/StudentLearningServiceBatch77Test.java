package com.olp.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import java.util.*;
import java.time.*;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StudentLearningServiceBatch77Test {
    private final org.springframework.jdbc.core.JdbcTemplate jdbc = mock(org.springframework.jdbc.core.JdbcTemplate.class);
    private final EnrollmentCheckRepository enrollment = mock(EnrollmentCheckRepository.class);
    private final StudentLearningService service = new StudentLearningService(mock(LectureProgressRepository.class),
            mock(LectureMaterialRepository.class), mock(LectureBookmarkRepository.class), enrollment,
            mock(MaterialStorageService.class), jdbc);
    @Test void legacyConstructorReportsUnavailableLessonRepository() {
        when(jdbc.query(anyString(), org.mockito.ArgumentMatchers.<org.springframework.jdbc.core.RowMapper<Integer>>any(), eq(9)))
                .thenReturn(List.of(4));
        when(enrollment.isStudentEnrolled(3,4)).thenReturn(true);
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.getLessonForStudent(3,9));
        assertEquals(500,ex.getStatusCode().value());
    }
    @Test void bookmarkQueryMapsDatabaseColumns() throws Exception {
        java.sql.ResultSet rs = mock(java.sql.ResultSet.class);
        when(rs.getLong("bookmark_id")).thenReturn(1L); when(rs.getLong("lecture_id")).thenReturn(2L);
        when(rs.getString("lecture_title")).thenReturn("Lecture"); when(rs.getLong("course_id")).thenReturn(4L);
        when(rs.getString("course_title")).thenReturn("Course");
        when(rs.getTimestamp("created_at")).thenReturn(java.sql.Timestamp.valueOf("2026-12-01 10:00:00"));
        when(jdbc.query(anyString(), org.mockito.ArgumentMatchers.<org.springframework.jdbc.core.RowMapper<LectureBookmarkResponse>>any(), eq(3)))
                .thenAnswer(i -> List.of(i.<org.springframework.jdbc.core.RowMapper<LectureBookmarkResponse>>getArgument(1).mapRow(rs,0)));
        var result = service.getBookmarkedLectures(3);
        assertEquals(1,result.size());
        assertEquals(Long.valueOf(1),result.get(0).getBookmarkId());
        assertEquals(Long.valueOf(2),result.get(0).getLectureId());
        assertEquals("Lecture",result.get(0).getLectureTitle());
        assertEquals(Long.valueOf(4),result.get(0).getCourseId());
        assertEquals("Course",result.get(0).getCourseTitle());
        assertEquals(LocalDateTime.of(2026,12,1,10,0),result.get(0).getBookmarkedAt());
    }
    @Test void searchQueryMapsDatabaseColumnsAndTrimsKeyword() throws Exception {
        java.sql.ResultSet rs = mock(java.sql.ResultSet.class);
        when(rs.getLong("lecture_id")).thenReturn(2L); when(rs.getString("lecture_title")).thenReturn("Java");
        when(rs.getString("youtube_url")).thenReturn("video"); when(rs.getInt("order_index")).thenReturn(1);
        when(rs.getLong("course_id")).thenReturn(4L); when(rs.getString("course_title")).thenReturn("Course");
        when(enrollment.isStudentEnrolled(3,4)).thenReturn(true);
        when(jdbc.query(anyString(), org.mockito.ArgumentMatchers.<org.springframework.jdbc.core.RowMapper<LectureSearchResult>>any(), eq(4),eq("%Java%")))
                .thenAnswer(i -> List.of(i.<org.springframework.jdbc.core.RowMapper<LectureSearchResult>>getArgument(1).mapRow(rs,0)));
        var result = service.searchCourseLectures(3,4," Java ");
        assertEquals(1,result.size());
        assertEquals(Long.valueOf(2),result.get(0).getLectureId());
        assertEquals("Java",result.get(0).getTitle());
        assertEquals("video",result.get(0).getVideoUrl());
        assertEquals(Integer.valueOf(1),result.get(0).getOrderIndex());
        assertEquals(Long.valueOf(4),result.get(0).getCourseId());
        assertEquals("Course",result.get(0).getCourseTitle());
    }
}
