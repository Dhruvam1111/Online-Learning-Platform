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
class CourseStructureServiceBatch144Test {

    final CourseRepository courses=mock(CourseRepository.class);final CourseModuleRepository modules=mock(CourseModuleRepository.class);final CourseSectionRepository sections=mock(CourseSectionRepository.class);final LessonRepository lessons=mock(LessonRepository.class);
    final CourseStructureService service=new CourseStructureService(courses,modules,sections,lessons,mock(UserRepository.class));
    User setup(){User u=new User();u.setId(1);u.setRole("admin");u.setAccountStatus("active");Course c=new Course();c.setId(2);c.setStatus(CourseStatus.DRAFT);CourseModule m=new CourseModule();CourseSection s=new CourseSection();Lesson l=new Lesson();when(courses.findById(2)).thenReturn(Optional.of(c));when(modules.findByIdAndCourseId(3,2)).thenReturn(Optional.of(m));when(sections.findByIdAndModuleId(4,3)).thenReturn(Optional.of(s));when(lessons.findByIdAndSectionId(5,4)).thenReturn(Optional.of(l));return u;}
    @Test void updateModuleRejectsBlankAndLongTitle(){User a=setup();assertEquals("Module title cannot be blank",assertThrows(IllegalArgumentException.class,()->service.updateModule(a,2,3,new CourseModuleRequest(" "))).getMessage());assertEquals("Module title must be 200 characters or fewer",assertThrows(IllegalArgumentException.class,()->service.updateModule(a,2,3,new CourseModuleRequest("x".repeat(201)))).getMessage());verify(modules,never()).save(any());}
    @Test void updateSectionRejectsBlankAndLongTitle(){User a=setup();assertEquals("Section title cannot be blank",assertThrows(IllegalArgumentException.class,()->service.updateSection(a,2,3,4,new CourseSectionRequest(" "))).getMessage());assertEquals("Section title must be 200 characters or fewer",assertThrows(IllegalArgumentException.class,()->service.updateSection(a,2,3,4,new CourseSectionRequest("x".repeat(201)))).getMessage());verify(sections,never()).save(any());}
    @Test void updateLessonRejectsBlankAndLongTitle(){User a=setup();assertEquals("Lesson title cannot be blank",assertThrows(IllegalArgumentException.class,()->service.updateLesson(a,2,3,4,5,new LessonRequest(" ","VIDEO"))).getMessage());assertEquals("Lesson title must be 200 characters or fewer",assertThrows(IllegalArgumentException.class,()->service.updateLesson(a,2,3,4,5,new LessonRequest("x".repeat(201),"VIDEO"))).getMessage());verify(lessons,never()).save(any());}
    @Test void reorderLessonsRejectsEmptyList(){User a=setup();assertEquals("Ordered IDs list cannot be empty",assertThrows(IllegalArgumentException.class,()->service.reorderLessons(a,2,3,4,new ReorderStructureRequest(List.of()))).getMessage());verify(lessons,never()).save(any());}

}
