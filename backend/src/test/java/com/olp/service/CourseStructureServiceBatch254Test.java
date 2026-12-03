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
class CourseStructureServiceBatch254Test {

    final CourseRepository courses=mock(CourseRepository.class);
    final CourseModuleRepository modules=mock(CourseModuleRepository.class);
    final CourseSectionRepository sections=mock(CourseSectionRepository.class);
    final LessonRepository lessons=mock(LessonRepository.class);
    final CourseStructureService service=new CourseStructureService(courses,modules,sections,lessons,null);
    final User admin=new User();
    void setup(){admin.setId(254);admin.setRole("admin");admin.setAccountStatus("active");Course c=new Course();c.setId(254);c.setStatus(CourseStatus.DRAFT);when(courses.findById(254)).thenReturn(Optional.of(c));when(modules.findByIdAndCourseId(255,254)).thenReturn(Optional.of(mock(CourseModule.class)));when(sections.findByIdAndModuleId(256,255)).thenReturn(Optional.of(mock(CourseSection.class)));when(lessons.findByIdAndSectionId(257,256)).thenReturn(Optional.of(mock(Lesson.class)));}
    @Test void nullAndWhitespaceTitlesAreRejectedBeforeCurriculumChanges(){setup();for(String title:Arrays.asList(null,"   ")){CourseModuleRequest m=new CourseModuleRequest();m.setTitle(title);CourseSectionRequest s=new CourseSectionRequest();s.setTitle(title);LessonRequest l=new LessonRequest();l.setTitle(title);assertThrows(IllegalArgumentException.class,()->service.createModule(admin,254,m));assertThrows(IllegalArgumentException.class,()->service.updateModule(admin,254,255,m));assertThrows(IllegalArgumentException.class,()->service.createSection(admin,254,255,s));assertThrows(IllegalArgumentException.class,()->service.updateSection(admin,254,255,256,s));assertThrows(IllegalArgumentException.class,()->service.createLesson(admin,254,255,256,l));assertThrows(IllegalArgumentException.class,()->service.updateLesson(admin,254,255,256,257,l));}verify(modules,never()).save(any());verify(sections,never()).save(any());verify(lessons,never()).save(any());}
    @Test void missingReorderListsAreRejectedBeforeAnyWrites(){setup();for(ReorderStructureRequest r:Arrays.asList(null,new ReorderStructureRequest(null),new ReorderStructureRequest(List.of()))){assertThrows(IllegalArgumentException.class,()->service.reorderModules(admin,254,r));assertThrows(IllegalArgumentException.class,()->service.reorderSections(admin,254,255,r));assertThrows(IllegalArgumentException.class,()->service.reorderLessons(admin,254,255,256,r));}verify(modules,never()).save(any());verify(sections,never()).save(any());verify(lessons,never()).save(any());}

}
