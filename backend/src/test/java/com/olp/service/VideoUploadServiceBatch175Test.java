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
class VideoUploadServiceBatch175Test {

    final VideoUploadRepository videos=mock(VideoUploadRepository.class);final LessonRepository lessons=mock(LessonRepository.class);final VideoStorageService storage=mock(VideoStorageService.class);final ContentDeclarationService declarations=mock(ContentDeclarationService.class);
    final VideoUploadService service=new VideoUploadService(videos,lessons,mock(CourseRepository.class),mock(CourseInstructorRepository.class),mock(UserRepository.class),storage,mock(VideoTranscodeService.class),declarations,mock(EmailService.class),mock(ApplicationEventPublisher.class));
    User admin(){User u=new User();u.setId(71);u.setRole("admin");return u;}
    @Test void missingLessonCannotResolveVideo(){when(lessons.findById(72)).thenReturn(Optional.empty());assertEquals("Lesson not found with id: 72",assertThrows(ResourceNotFoundException.class,()->service.getVideoByLesson(admin(),72)).getMessage());verifyNoInteractions(videos);}
    @Test void cancelledUploadCanRetryUsingOriginalMetadata(){User u=admin();Course c=new Course();c.setId(71);CourseModule m=new CourseModule();m.setCourse(c);CourseSection s=new CourseSection();s.setModule(m);Lesson l=new Lesson();l.setId(72);l.setSection(s);l.setLessonType(LessonType.VIDEO);VideoUpload failed=new VideoUpload("old",l,u,"lecture.mp4","video/mp4",20L,10L,2);failed.setStatus(VideoUploadStatus.CANCELLED);when(videos.findById("old")).thenReturn(Optional.of(failed));when(lessons.findById(72)).thenReturn(Optional.of(l));when(videos.save(any(VideoUpload.class))).thenAnswer(i->i.getArgument(0));InitiateVideoUploadRequest req=new InitiateVideoUploadRequest();req.setTotalBytes(0L);req.setChunkSize(0L);var result=service.retryUploadAfterFailure(u,"old",req);assertEquals("lecture.mp4",result.getFilename());assertEquals(Long.valueOf(20),result.getTotalBytes());assertEquals(Long.valueOf(10),result.getChunkSize());assertEquals(VideoUploadStatus.CANCELLED,failed.getStatus());verify(declarations).assertDeclared(72);}

}
