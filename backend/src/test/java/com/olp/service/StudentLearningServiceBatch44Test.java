package com.olp.service;

import com.olp.dto.LectureMaterialResponse;
import com.olp.dto.LessonResponse;
import com.olp.dto.MaterialViewerResponse;
import com.olp.dto.ResourceAndMetadata;
import com.olp.entity.LectureBookmark;
import com.olp.entity.LectureMaterial;
import com.olp.entity.LectureProgress;
import com.olp.entity.Lesson;
import com.olp.repository.EnrollmentCheckRepository;
import com.olp.repository.LectureBookmarkRepository;
import com.olp.repository.LectureMaterialRepository;
import com.olp.repository.LectureProgressRepository;
import com.olp.repository.LessonRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentLearningServiceBatch44Test {

    @Mock
    private LectureProgressRepository lectureProgressRepository;
    @Mock
    private LectureMaterialRepository lectureMaterialRepository;
    @Mock
    private LectureBookmarkRepository lectureBookmarkRepository;
    @Mock
    private EnrollmentCheckRepository enrollmentCheckRepository;
    @Mock
    private MaterialStorageService materialStorageService;
    @Mock
    private JdbcTemplate jdbcTemplate;
    @Mock
    private LessonRepository lessonRepository;

    @InjectMocks
    private StudentLearningService studentLearningService;

    private final Integer studentId = 50;
    private final Integer courseId = 100;
    private final Integer lectureId = 10;
    private final Integer lessonId = 20;
    private final Integer moduleId = 30;

    private LectureMaterial downloadableMaterial;
    private LectureMaterial viewOnlyMaterial;

    @BeforeEach
    void setUp() {
        downloadableMaterial = new LectureMaterial(lessonId, null, null, 1, "Cheatsheet", "cheatsheet.pdf",
                "uploads/materials/cheatsheet.pdf", "pdf", "application/pdf", 2048L, true);
        downloadableMaterial.setId(101);

        viewOnlyMaterial = new LectureMaterial(lessonId, null, null, 1, "Lecture Notes", "notes.pdf",
                "uploads/materials/notes.pdf", "pdf", "application/pdf", 4096L, false);
        viewOnlyMaterial.setId(102);
    }

    private void mockLessonCourseLookup() {
        when(jdbcTemplate.query(anyString(), ArgumentMatchers.<RowMapper<Integer>>any(), eq(lessonId)))
                .thenReturn(List.of(courseId));
    }



    @Test void absentMaterialAssociationReturnsNotFound() {
        assertEquals(HttpStatus.NOT_FOUND,assertThrows(ResponseStatusException.class,()->studentLearningService.getCourseIdForMaterial(null)).getStatusCode());
        LectureMaterial m = new LectureMaterial();
        assertEquals(HttpStatus.NOT_FOUND,assertThrows(ResponseStatusException.class,()->studentLearningService.getCourseIdForMaterial(m)).getStatusCode());
        verifyNoInteractions(jdbcTemplate);
    }
    @Test void deletedMaterialCannotBeReadOrDownloaded() {
        LectureMaterial m = mock(LectureMaterial.class); when(m.getDeletedAt()).thenReturn(java.time.LocalDateTime.now());
        when(lectureMaterialRepository.findById(101)).thenReturn(Optional.of(m));
        assertEquals(HttpStatus.NOT_FOUND,assertThrows(ResponseStatusException.class,()->studentLearningService.downloadMaterial(studentId,101)).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND,assertThrows(ResponseStatusException.class,()->studentLearningService.viewMaterial(studentId,101)).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND,assertThrows(ResponseStatusException.class,()->studentLearningService.getMaterialViewerInfo(studentId,101)).getStatusCode());
        verifyNoInteractions(materialStorageService);
    }
    @Test void lectureMaterialCourseLookupUsesLectureId() {
        LectureMaterial m = mock(LectureMaterial.class); when(m.getLectureId()).thenReturn(lectureId);
        when(jdbcTemplate.query(anyString(),ArgumentMatchers.<RowMapper<Integer>>any(),eq(lectureId))).thenReturn(List.of(courseId));
        assertEquals(courseId,studentLearningService.getCourseIdForMaterial(m));
    }
    @Test void moduleLookupMissingReturnsNotFound() {
        LectureMaterial m = new LectureMaterial(); m.setModuleId(moduleId);
        when(jdbcTemplate.query(anyString(),ArgumentMatchers.<RowMapper<Integer>>any(),eq(moduleId))).thenReturn(List.of());
        assertEquals(HttpStatus.NOT_FOUND,assertThrows(ResponseStatusException.class,()->studentLearningService.getCourseIdForMaterial(m)).getStatusCode());
    }
    @Test void searchRejectsUnenrolledStudent() {
        when(enrollmentCheckRepository.isStudentEnrolled(studentId,courseId)).thenReturn(false);
        assertEquals(HttpStatus.FORBIDDEN,assertThrows(ResponseStatusException.class,()->studentLearningService.searchCourseLectures(studentId,courseId,"routing")).getStatusCode());
        verifyNoInteractions(jdbcTemplate);
    }

}
