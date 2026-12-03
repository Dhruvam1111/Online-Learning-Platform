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
class ContentDeclarationServiceBatch117Test {

    final ContentDeclarationRepository declarations=mock(ContentDeclarationRepository.class);
    final CourseRepository courses=mock(CourseRepository.class);
    final LessonRepository lessons=mock(LessonRepository.class);
    final UserRepository users=mock(UserRepository.class);
    final ContentDeclarationService service=new ContentDeclarationService(declarations,courses,lessons,mock(CourseInstructorRepository.class),users);
    final User instructor=new User();
    void missingDeclaration(Runnable action){
        when(declarations.findById(8)).thenReturn(Optional.empty());
        assertEquals("Content declaration not found with id: 8",assertThrows(ResourceNotFoundException.class,action::run).getMessage());
        verify(declarations,never()).save(any());
    }
    @Test void deletedDeclarationCannotBeRead(){missingDeclaration(()->service.getDeclarationById(8,instructor));}
    @Test void deletedDeclarationCannotReceiveTakedownResponse(){missingDeclaration(()->service.respondToTakedown(8,instructor,null));}
    @Test void deletedDeclarationCannotBeRemoved(){missingDeclaration(()->service.removeContent(8,instructor));}
    @Test void deletedDeclarationCannotBeReplaced(){missingDeclaration(()->service.replaceContent(8,instructor,null));}
    @Test void missingCourseCannotListDeclarations(){when(courses.findById(9)).thenReturn(Optional.empty());assertEquals("Course not found with id: 9",assertThrows(ResourceNotFoundException.class,()->service.getDeclarationsByCourse(9,instructor)).getMessage());verifyNoInteractions(declarations);}
    @Test void missingCourseCannotCheckStatus(){when(courses.findById(9)).thenReturn(Optional.empty());assertEquals("Course not found with id: 9",assertThrows(ResourceNotFoundException.class,()->service.checkDeclarationStatus(9,2,instructor)).getMessage());verifyNoInteractions(declarations);}
    @Test void deletedLessonCannotBeDeclared(){when(lessons.findById(2)).thenReturn(Optional.empty());assertEquals("Lesson not found with id: 2",assertThrows(ResourceNotFoundException.class,()->service.assertDeclared(2)).getMessage());verifyNoInteractions(declarations);}
    @Test void deletedLessonHasNoDeclaration(){when(lessons.findById(2)).thenReturn(Optional.empty());assertEquals("Lesson not found with id: 2",assertThrows(ResourceNotFoundException.class,()->service.getDeclarationByLesson(2,instructor)).getMessage());verifyNoInteractions(courses,declarations);}
    @Test void missingLessonCourseCannotBeRead(){Course c=new Course();c.setId(9);CourseModule m=new CourseModule();m.setCourse(c);CourseSection s=new CourseSection();s.setModule(m);Lesson l=new Lesson();l.setSection(s);when(lessons.findById(2)).thenReturn(Optional.of(l));when(courses.findById(9)).thenReturn(Optional.empty());assertEquals("Course not found with id: 9",assertThrows(ResourceNotFoundException.class,()->service.getDeclarationByLesson(2,instructor)).getMessage());verifyNoInteractions(declarations);}
    @Test void unknownEmailCannotResolveInstructor(){Authentication auth=mock(Authentication.class);when(auth.getPrincipal()).thenReturn("gone@example.test");when(auth.getName()).thenReturn("gone@example.test");when(users.findByEmail("gone@example.test")).thenReturn(Optional.empty());assertEquals("User not found with email: gone@example.test",assertThrows(ResourceNotFoundException.class,()->service.resolveUser(auth)).getMessage());}

}
