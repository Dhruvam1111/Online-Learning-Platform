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
class VideoUploadServiceBatch148Test {

    final VideoUploadRepository videos=mock(VideoUploadRepository.class);
    final LessonRepository lessons=mock(LessonRepository.class);
    final CourseInstructorRepository instructors=mock(CourseInstructorRepository.class);
    final VideoUploadService service=new VideoUploadService(videos,lessons,mock(CourseRepository.class),instructors,mock(UserRepository.class),mock(VideoStorageService.class),mock(VideoTranscodeService.class),mock(ContentDeclarationService.class),mock(EmailService.class),mock(ApplicationEventPublisher.class));
    User actor(String role){User u=new User();u.setId(7);u.setRole(role);return u;}
    Course hierarchy(){Course c=new Course();c.setId(5);c.setTitle("Networks");CourseModule m=new CourseModule();m.setCourse(c);CourseSection s=new CourseSection();s.setModule(m);Lesson l=new Lesson();l.setId(9);l.setSection(s);when(lessons.findById(9)).thenReturn(Optional.of(l));return c;}
    @Test void authorizedAdminGetsSpecificMissingVideoError(){hierarchy();when(videos.findFirstByLessonIdOrderByCreatedAtDesc(9)).thenReturn(Optional.empty());assertEquals("No video upload found for lesson id: 9",assertThrows(ResourceNotFoundException.class,()->service.getVideoByLesson(actor("admin"),9)).getMessage());verify(videos).findFirstByLessonIdOrderByCreatedAtDesc(9);}
    @Test void coInstructorCanReachVideoLookup(){hierarchy();when(instructors.existsByCourseIdAndInstructorId(5,7)).thenReturn(true);when(videos.findFirstByLessonIdOrderByCreatedAtDesc(9)).thenReturn(Optional.empty());assertEquals("No video upload found for lesson id: 9",assertThrows(ResourceNotFoundException.class,()->service.getVideoByLesson(actor("instructor"),9)).getMessage());verify(instructors).existsByCourseIdAndInstructorId(5,7);}
    @Test void unrelatedInstructorCannotLookUpVideo(){hierarchy();assertThrows(org.springframework.security.access.AccessDeniedException.class,()->service.getVideoByLesson(actor("instructor"),9));verifyNoInteractions(videos);}

}
