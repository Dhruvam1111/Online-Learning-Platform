package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.service.*;
import com.olp.exception.*;
import com.olp.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.context.ApplicationEventPublisher;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class StudentLearningServiceBatch103Test {

    final org.springframework.jdbc.core.JdbcTemplate jdbc=mock(org.springframework.jdbc.core.JdbcTemplate.class);
    final LectureMaterialRepository materials=mock(LectureMaterialRepository.class);
    final LessonRepository lessons=mock(LessonRepository.class);
    final EnrollmentCheckRepository enrollment=mock(EnrollmentCheckRepository.class);
    final MaterialStorageService storage=mock(MaterialStorageService.class);
    final StudentLearningService service=new StudentLearningService(mock(LectureProgressRepository.class),materials,mock(LectureBookmarkRepository.class),enrollment,storage,jdbc,lessons);
    void lookup(int id,List<Integer> result){when(jdbc.query(anyString(),org.mockito.ArgumentMatchers.<org.springframework.jdbc.core.RowMapper<Integer>>any(),eq(id))).thenReturn(result);}
    void enrolled(){lookup(4,List.of(8));when(enrollment.isStudentEnrolled(1,8)).thenReturn(true);}
    LectureMaterial lessonMaterial(boolean released){LectureMaterial m=new LectureMaterial();m.setLectureId(null);m.setModuleId(null);m.setLessonId(4);m.setIsReleased(released);m.setReleaseAt(LocalDateTime.now(java.time.ZoneOffset.UTC).plusDays(1));when(materials.findById(9)).thenReturn(Optional.of(m));return m;}
    void unavailableLesson(){Lesson l=new Lesson();l.setIsReleased(false);l.setReleaseAt(LocalDateTime.now(java.time.ZoneOffset.UTC).plusDays(1));when(lessons.findById(4)).thenReturn(Optional.of(l));}
    void forbidden(org.junit.jupiter.api.function.Executable e){assertEquals(org.springframework.http.HttpStatus.FORBIDDEN,assertThrows(org.springframework.web.server.ResponseStatusException.class,e).getStatusCode());}
    @Test void nonexistentLectureAndLessonReturnNotFound(){lookup(4,List.of());assertEquals(org.springframework.http.HttpStatus.NOT_FOUND,assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.getLectureMaterials(1,4)).getStatusCode());assertEquals(org.springframework.http.HttpStatus.NOT_FOUND,assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.getLessonMaterials(1,4)).getStatusCode());}
    @Test void moduleMaterialResolvesCourse(){LectureMaterial m=new LectureMaterial();m.setLectureId(null);m.setLessonId(null);m.setModuleId(4);lookup(4,List.of(8));assertEquals(Integer.valueOf(8),service.getCourseIdForMaterial(m));}
    @Test void lessonMaterialListingBlockedBeforeRelease(){enrolled();unavailableLesson();forbidden(()->service.getLessonMaterials(1,4));verifyNoInteractions(materials);}
    @Test void unreleasedMaterialCannotBeViewed(){enrolled();lessonMaterial(false);forbidden(()->service.viewMaterial(1,9));forbidden(()->service.getMaterialViewerInfo(1,9));verifyNoInteractions(storage);}
    @Test void releasedMaterialStillBlockedByUnreleasedParent(){enrolled();lessonMaterial(true);unavailableLesson();forbidden(()->service.downloadMaterial(1,9));forbidden(()->service.getMaterialViewerInfo(1,9));forbidden(()->service.viewMaterial(1,9));verifyNoInteractions(storage);}

}
