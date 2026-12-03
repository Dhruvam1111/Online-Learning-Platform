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
class VideoUploadServiceBatch200Test {

    final VideoUploadRepository videos=mock(VideoUploadRepository.class);final LessonRepository lessons=mock(LessonRepository.class);final VideoUploadService s=new VideoUploadService(videos,lessons,mock(CourseRepository.class),mock(CourseInstructorRepository.class),mock(UserRepository.class),mock(VideoStorageService.class),mock(VideoTranscodeService.class),mock(ContentDeclarationService.class),mock(EmailService.class),mock(ApplicationEventPublisher.class));
    @Test void zeroLengthInitializationStillAllocatesOneChunk(){User admin=new User();admin.setId(196);admin.setRole("admin");Course c=new Course();c.setId(197);CourseModule m=new CourseModule();m.setCourse(c);CourseSection sec=new CourseSection();sec.setModule(m);Lesson l=new Lesson();l.setId(198);l.setSection(sec);l.setLessonType(LessonType.VIDEO);when(lessons.findById(198)).thenReturn(Optional.of(l));when(videos.save(any(VideoUpload.class))).thenAnswer(i->i.getArgument(0));InitiateVideoUploadRequest req=new InitiateVideoUploadRequest();req.setLessonId(198);req.setFilename("lecture.mp4");req.setFileType("video/mp4");req.setChunkSize(10L);req.setTotalBytes(0L);assertEquals(1,s.initiateUpload(admin,req).getTotalChunks());}
    @Test void instructorAccessRejectsMissingCourseAndPrincipal(){assertThrows(ResourceNotFoundException.class,()->org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"assertInstructorAccess",null,new User()));assertThrows(org.springframework.security.access.AccessDeniedException.class,()->org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"assertInstructorAccess",new Course(),null));}

}
