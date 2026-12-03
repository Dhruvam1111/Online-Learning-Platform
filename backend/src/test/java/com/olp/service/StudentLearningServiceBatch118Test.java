package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import com.olp.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.mock.web.MockMultipartFile;
import org.mockito.ArgumentCaptor;
import java.util.*;
import java.time.*;
import java.sql.ResultSet;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class StudentLearningServiceBatch118Test {

    final LectureMaterialRepository materials=mock(LectureMaterialRepository.class);
    final EnrollmentCheckRepository enrollment=mock(EnrollmentCheckRepository.class);
    final JdbcTemplate jdbc=mock(JdbcTemplate.class);
    final LessonRepository lessons=mock(LessonRepository.class);
    final MaterialStorageService storage=mock(MaterialStorageService.class);
    final StudentLearningService service=new StudentLearningService(mock(LectureProgressRepository.class),materials,mock(LectureBookmarkRepository.class),enrollment,storage,jdbc,lessons);
    void mapCourseId(int resourceId) throws Exception {
        ResultSet rs=mock(ResultSet.class);when(rs.getInt("course_id")).thenReturn(10);
        when(jdbc.query(anyString(),org.mockito.ArgumentMatchers.<RowMapper<Integer>>any(),eq(resourceId))).thenAnswer(invocation->{RowMapper<Integer> mapper=invocation.getArgument(1);return List.of(mapper.mapRow(rs,0));});
        when(enrollment.isStudentEnrolled(1,10)).thenReturn(true);
    }
    @Test void lectureQueryMapsCourseIdAndExcludesDeletedMaterial() throws Exception {mapCourseId(2);LectureMaterial m=new LectureMaterial();m.setDeletedAt(LocalDateTime.of(2025,1,1,0,0));when(materials.findByLectureId(2)).thenReturn(List.of(m));assertTrue(service.getLectureMaterials(1,2).isEmpty());verify(enrollment).isStudentEnrolled(1,10);}
    @Test void moduleQueryMapsCourseIdAndExcludesDeletedMaterial() throws Exception {mapCourseId(3);LectureMaterial m=new LectureMaterial();m.setDeletedAt(LocalDateTime.of(2025,1,1,0,0));when(materials.findByModuleId(3)).thenReturn(List.of(m));assertTrue(service.getModuleMaterials(1,3).isEmpty());verify(enrollment).isStudentEnrolled(1,10);}
    @Test void lessonQueryMapsCourseIdButDeletedLessonCannotBeRead() throws Exception {mapCourseId(4);when(lessons.findById(4)).thenReturn(Optional.empty());ResponseStatusException e=assertThrows(ResponseStatusException.class,()->service.getLessonForStudent(1,4));assertEquals(404,e.getStatusCode().value());assertEquals("Lesson not found with id: 4",e.getReason());verify(enrollment).isStudentEnrolled(1,10);}
    @Test void nonexistentMaterialCannotBeStreamed(){when(materials.findById(5)).thenReturn(Optional.empty());ResponseStatusException e=assertThrows(ResponseStatusException.class,()->service.viewMaterial(1,5));assertEquals(404,e.getStatusCode().value());assertEquals("Material not found with id: 5",e.getReason());verifyNoInteractions(enrollment,storage);}
    @Test void nonexistentMaterialHasNoViewerMetadata(){when(materials.findById(5)).thenReturn(Optional.empty());ResponseStatusException e=assertThrows(ResponseStatusException.class,()->service.getMaterialViewerInfo(1,5));assertEquals(404,e.getStatusCode().value());assertEquals("Material not found with id: 5",e.getReason());verifyNoInteractions(enrollment,storage);}

}
