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
class VideoUploadServiceBatch170Test {

    final VideoUploadRepository videos=mock(VideoUploadRepository.class);final LessonRepository lessons=mock(LessonRepository.class);final VideoStorageService storage=mock(VideoStorageService.class);final VideoTranscodeService transcode=mock(VideoTranscodeService.class);final ContentDeclarationService declarations=mock(ContentDeclarationService.class);
    final VideoUploadService service=new VideoUploadService(videos,lessons,mock(CourseRepository.class),mock(CourseInstructorRepository.class),mock(UserRepository.class),storage,transcode,declarations,mock(EmailService.class),mock(ApplicationEventPublisher.class));
    User admin(){User u=new User();u.setId(31);u.setRole("admin");return u;}
    Lesson lesson(){Course c=new Course();c.setId(32);CourseModule m=new CourseModule();m.setCourse(c);CourseSection s=new CourseSection();s.setModule(m);Lesson l=new Lesson();l.setId(33);l.setSection(s);l.setLessonType(LessonType.VIDEO);return l;}
    @Test void initializationIoFailureDoesNotSaveSession() throws Exception {when(lessons.findById(33)).thenReturn(Optional.of(lesson()));doThrow(new java.io.IOException("disk unavailable")).when(storage).initSession(anyString());InitiateVideoUploadRequest req=new InitiateVideoUploadRequest();req.setLessonId(33);req.setFilename("lecture.mp4");req.setFileType("video/mp4");req.setChunkSize(10L);req.setTotalBytes(20L);var ex=assertThrows(RuntimeException.class,()->service.initiateUpload(admin(),req));assertEquals("Could not initialize video upload session",ex.getMessage());assertInstanceOf(java.io.IOException.class,ex.getCause());verifyNoInteractions(videos);}
    @Test void chunkWriteFailureDoesNotAdvanceUpload() throws Exception {User u=admin();VideoUpload v=new VideoUpload("session",lesson(),u,"lecture.mp4","video/mp4",20L,10L,2);when(videos.findById("session")).thenReturn(Optional.of(v));when(storage.saveChunk(eq("session"),eq(0),any(java.io.InputStream.class))).thenThrow(new java.io.IOException("write error"));var ex=assertThrows(RuntimeException.class,()->service.uploadChunk(u,"session",0,new MockMultipartFile("file",new byte[]{1})));assertEquals("Error writing video chunk to disk",ex.getMessage());assertEquals(VideoUploadStatus.INITIATED,v.getStatus());verify(videos,never()).save(any());}
    @Test void assemblyFailureMarksSessionFailedWithoutTranscoding() throws Exception {User u=admin();VideoUpload v=new VideoUpload("session",lesson(),u,"lecture.mp4","video/mp4",10L,10L,1);when(videos.findById("session")).thenReturn(Optional.of(v));when(storage.getUploadedChunkIndices("session")).thenReturn(List.of(0));when(storage.assembleChunks("session","lecture.mp4",1)).thenThrow(new java.io.IOException("assembly error"));when(videos.save(v)).thenReturn(v);var result=service.uploadChunk(u,"session",0,new MockMultipartFile("file",new byte[]{1}));assertEquals(VideoUploadStatus.FAILED,result.getStatus());assertEquals("Failed to assemble uploaded chunks: assembly error",v.getFailureReason());verify(videos).save(v);verifyNoInteractions(transcode);}

}
