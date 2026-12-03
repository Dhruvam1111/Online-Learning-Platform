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
class VideoUploadServiceBatch235Test {

    @Test void readyWebhookUsesExistingStoragePathWhenHlsMissing(){VideoUploadRepository uploads=mock(VideoUploadRepository.class);LessonRepository lessons=mock(LessonRepository.class);ApplicationEventPublisher events=mock(ApplicationEventPublisher.class);var s=new VideoUploadService(uploads,lessons,null,null,null,null,null,null,null,events);s.setWebhookSecret("local-test-secret");VideoUpload u=new VideoUpload();u.setId("235");u.setStatus(VideoUploadStatus.TRANSCODING);u.setStoragePath("media/original.mp4");Lesson l=new Lesson();u.setLesson(l);when(uploads.findById("235")).thenReturn(Optional.of(u));when(uploads.save(u)).thenReturn(u);TranscoderWebhookRequest r=new TranscoderWebhookRequest();r.setUploadId("235");r.setStatus(VideoUploadStatus.READY);r.setHlsUrl(" ");s.processTranscoderWebhook("local-test-secret",r);assertEquals("media/original.mp4",l.getContentUrl());assertEquals(VideoUploadStatus.READY,u.getStatus());verify(lessons).save(l);}

}
