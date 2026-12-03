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
class CourseStructureServiceBatch100Test {

    final CourseRepository courses=mock(CourseRepository.class);final CourseModuleRepository modules=mock(CourseModuleRepository.class);final CourseSectionRepository sections=mock(CourseSectionRepository.class);final LessonRepository lessons=mock(LessonRepository.class);
    final CourseStructureService service=new CourseStructureService(courses,modules,sections,lessons,mock(UserRepository.class));
    User admin(){User u=new User();u.setId(1);u.setRole("admin");u.setAccountStatus("active");return u;}
    Course course(){Course c=new Course();c.setId(2);c.setStatus(CourseStatus.DRAFT);when(courses.findById(2)).thenReturn(Optional.of(c));return c;}
    @Test void rejectsOverlongModuleTitleAndEmptyReorder(){course();User a=admin();assertThrows(IllegalArgumentException.class,()->service.createModule(a,2,new CourseModuleRequest("x".repeat(201))));assertThrows(IllegalArgumentException.class,()->service.reorderModules(a,2,new ReorderStructureRequest(List.of())));verifyNoInteractions(modules);}
    @Test void rejectsBlankAndOverlongSectionTitles(){course();CourseModule m=new CourseModule();when(modules.findByIdAndCourseId(3,2)).thenReturn(Optional.of(m));User a=admin();assertThrows(IllegalArgumentException.class,()->service.createSection(a,2,3,new CourseSectionRequest(" ")));assertThrows(IllegalArgumentException.class,()->service.createSection(a,2,3,new CourseSectionRequest("x".repeat(201))));verifyNoInteractions(sections);}
    @Test void rejectsBlankAndOverlongLessonTitles(){course();CourseModule m=new CourseModule();CourseSection s=new CourseSection();when(modules.findByIdAndCourseId(3,2)).thenReturn(Optional.of(m));when(sections.findByIdAndModuleId(4,3)).thenReturn(Optional.of(s));User a=admin();assertThrows(IllegalArgumentException.class,()->service.createLesson(a,2,3,4,new LessonRequest(" ","VIDEO")));assertThrows(IllegalArgumentException.class,()->service.createLesson(a,2,3,4,new LessonRequest("x".repeat(201),"VIDEO")));verifyNoInteractions(lessons);}
    @Test void legacyPublishedCourseReturnsToReview(){Course c=new Course();c.setStatus(CourseStatus.PUBLISHED);ReflectionTestUtils.invokeMethod(service,"handlePublishedCourseModification",c,admin(),"edited module");assertEquals(CourseStatus.PENDING_REVIEW,c.getStatus());verify(courses).save(c);}
    @Test void lessonLookupRequiresId(){assertThrows(IllegalArgumentException.class,()->ReflectionTestUtils.invokeMethod(service,"findAndVerifyLesson",4,(Object)null));assertThrows(ResourceNotFoundException.class,()->ReflectionTestUtils.invokeMethod(service,"findAndVerifyLesson",4,5));}

}
