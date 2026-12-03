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
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class VideoUploadServiceBatch114Test {

    @Test void lessonWithoutUploadReturnsNotFound(){
        VideoUploadRepository uploads=mock(VideoUploadRepository.class);LessonRepository lessons=mock(LessonRepository.class);
        VideoUploadService service=new VideoUploadService(uploads,lessons,mock(CourseRepository.class),mock(CourseInstructorRepository.class),mock(UserRepository.class),mock(VideoStorageService.class),mock(VideoTranscodeService.class),mock(ContentDeclarationService.class),mock(EmailService.class),mock(ApplicationEventPublisher.class));
        User admin=new User();admin.setId(1);admin.setRole("admin");Course course=new Course();course.setId(2);CourseModule module=new CourseModule();module.setCourse(course);CourseSection section=new CourseSection();section.setModule(module);Lesson lesson=new Lesson();lesson.setSection(section);
        when(lessons.findById(3)).thenReturn(Optional.of(lesson));when(uploads.findFirstByLessonIdOrderByCreatedAtDesc(3)).thenReturn(Optional.empty());
        assertEquals("No video upload found for lesson id: 3",assertThrows(ResourceNotFoundException.class,()->service.getVideoByLesson(admin,3)).getMessage());verify(uploads).findFirstByLessonIdOrderByCreatedAtDesc(3);
    }

}
