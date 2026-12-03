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
class CourseStructureServiceBatch177Test {

    final CourseRepository courses=mock(CourseRepository.class);
    final CourseModuleRepository modules=mock(CourseModuleRepository.class);
    final CourseSectionRepository sections=mock(CourseSectionRepository.class);
    final LessonRepository lessons=mock(LessonRepository.class);
    final CourseStructureService service=new CourseStructureService(courses,modules,sections,lessons,mock(UserRepository.class));
    User setup(){User u=new User();u.setId(71);u.setRole("admin");u.setAccountStatus("active");Course c=new Course();c.setId(72);c.setStatus(CourseStatus.DRAFT);CourseModule m=new CourseModule();m.setId(73);m.setCourse(c);CourseSection s=new CourseSection();s.setId(74);s.setModule(m);when(courses.findById(72)).thenReturn(Optional.of(c));when(modules.findByIdAndCourseId(73,72)).thenReturn(Optional.of(m));when(sections.findByIdAndModuleId(74,73)).thenReturn(Optional.of(s));return u;}
    @Test void explicitSectionOrderBypassesMaximumLookup(){User u=setup();when(sections.save(any(CourseSection.class))).thenAnswer(i->i.getArgument(0));var result=service.createSection(u,72,73,new CourseSectionRequest(" Section "," Description ",9));assertEquals(9,result.getOrderIndex());assertEquals("Section",result.getTitle());assertEquals("Description",result.getDescription());verify(sections,never()).findMaxOrderIndexByModuleId(anyInt());}
    @Test void explicitLessonOrderBypassesMaximumLookup(){User u=setup();when(lessons.save(any(Lesson.class))).thenAnswer(i->i.getArgument(0));var result=service.createLesson(u,72,73,74,new LessonRequest(" Lesson ","VIDEO"," Content "," https://example.test/video ",5,8,null));assertEquals(8,result.getOrderIndex());assertEquals("Content",result.getContent());assertEquals("https://example.test/video",result.getContentUrl());verify(lessons,never()).findMaxOrderIndexBySectionId(anyInt());}

}
