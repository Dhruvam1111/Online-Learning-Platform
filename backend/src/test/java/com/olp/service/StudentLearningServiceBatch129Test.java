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
class StudentLearningServiceBatch129Test {

    final LectureMaterialRepository materials=mock(LectureMaterialRepository.class);
    final EnrollmentCheckRepository enrollment=mock(EnrollmentCheckRepository.class);
    final JdbcTemplate jdbc=mock(JdbcTemplate.class);
    final StudentLearningService service=new StudentLearningService(mock(LectureProgressRepository.class),materials,mock(LectureBookmarkRepository.class),enrollment,mock(MaterialStorageService.class),jdbc);
    void allow(int id){when(jdbc.query(anyString(),org.mockito.ArgumentMatchers.<RowMapper<Integer>>any(),eq(id))).thenReturn(List.of(10));when(enrollment.isStudentEnrolled(1,10)).thenReturn(true);}
    LectureMaterial material(int id,int order,boolean download){LectureMaterial m=new LectureMaterial();m.setId(id);m.setTitle("Notes "+id);m.setOrderIndex(order);m.setIsDownloadable(download);m.setIsReleased(true);return m;}
    @Test void lectureMaterialsAreSortedAndDownloadLinksRespectPermissions(){allow(2);LectureMaterial a=material(5,2,true),b=material(6,1,false);a.setLectureId(2);b.setLectureId(2);when(materials.findByLectureId(2)).thenReturn(List.of(a,b));var result=service.getLectureMaterials(1,2);assertEquals(List.of(6L,5L),result.stream().map(LectureMaterialResponse::getId).toList());assertTrue(result.get(0).getViewOnly());assertNull(result.get(0).getDownloadUrl());assertEquals("/api/student/learning/materials/5/download",result.get(1).getDownloadUrl());}
    @Test void moduleMaterialsExcludeFutureReleaseAndSortAvailableEntries(){allow(3);LectureMaterial a=material(5,2,false),b=material(6,1,true),future=material(7,0,true);future.setIsReleased(false);future.setReleaseAt(LocalDateTime.now(ZoneOffset.UTC).plusYears(10));when(materials.findByModuleId(3)).thenReturn(List.of(a,future,b));var result=service.getModuleMaterials(1,3);assertEquals(List.of(6L,5L),result.stream().map(LectureMaterialResponse::getId).toList());assertNull(result.get(0).getLectureId());}

}
