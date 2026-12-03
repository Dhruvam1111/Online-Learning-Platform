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
class SupplementaryMaterialServiceBatch134Test {

    final LectureMaterialRepository materials=mock(LectureMaterialRepository.class);
    final CourseModuleRepository modules=mock(CourseModuleRepository.class);
    final LessonRepository lessons=mock(LessonRepository.class);
    final SupplementaryMaterialService service=new SupplementaryMaterialService(materials,lessons,modules,mock(LectureRepository.class),mock(CourseInstructorRepository.class),mock(UserRepository.class),mock(MaterialStorageService.class),mock(VirusScanner.class),mock(ContentDeclarationService.class));
    LectureMaterial material(int id,int order){LectureMaterial m=new LectureMaterial();m.setId(id);m.setOrderIndex(order);m.setTitle("Notes "+id);return m;}
    User admin(){User u=new User();u.setRole("admin");u.setId(1);return u;}
    @Test void moduleMaterialsSortByOrderThenIdAndExcludeDeleted(){Course c=new Course();c.setId(2);CourseModule module=new CourseModule();module.setCourse(c);when(modules.findById(3)).thenReturn(Optional.of(module));LectureMaterial a=material(6,2),b=material(5,2),d=material(7,1),deleted=material(4,0);deleted.setDeletedAt(LocalDateTime.of(2025,1,1,0,0));when(materials.findByModuleId(3)).thenReturn(List.of(a,deleted,b,d));assertEquals(List.of(7,5,6),service.getMaterialsByModule(admin(),3).stream().map(SupplementaryMaterialResponse::getId).toList());}
    @Test void lessonMaterialsUseIdAsTieBreaker(){Course c=new Course();c.setId(2);CourseModule m=new CourseModule();m.setCourse(c);CourseSection s=new CourseSection();s.setModule(m);Lesson l=new Lesson();l.setSection(s);when(lessons.findById(3)).thenReturn(Optional.of(l));when(materials.findByLessonId(3)).thenReturn(List.of(material(6,1),material(5,1)));assertEquals(List.of(5,6),service.getMaterialsByLesson(admin(),3).stream().map(SupplementaryMaterialResponse::getId).toList());}

}
