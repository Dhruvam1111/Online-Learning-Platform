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
class VideoTranscodeServiceBatch195Test {

    @org.junit.jupiter.api.io.TempDir java.nio.file.Path temp;
    final VideoUploadRepository uploads=mock(VideoUploadRepository.class); final LessonRepository lessons=mock(LessonRepository.class); final com.olp.service.storage.ObjectStorageService storage=mock(com.olp.service.storage.ObjectStorageService.class);
    final VideoTranscodeService service=new VideoTranscodeService(uploads,lessons,mock(EmailService.class),mock(ApplicationEventPublisher.class),storage);
    void requireFfmpeg() throws Exception {Process p;try{p=new ProcessBuilder("ffmpeg","-version").redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();}catch(java.io.IOException e){org.junit.jupiter.api.Assumptions.assumeTrue(false,"FFmpeg not installed");return;}boolean ended=p.waitFor(5,java.util.concurrent.TimeUnit.SECONDS);if(!ended)p.destroyForcibly();org.junit.jupiter.api.Assumptions.assumeTrue(ended && p.exitValue()==0,"FFmpeg not available");}
    VideoUpload run(java.nio.file.Path input){VideoUpload upload=new VideoUpload();upload.setId("batch195");upload.setStoragePath(input.toString());upload.setStatus(VideoUploadStatus.COMPLETED);when(uploads.findById("batch195")).thenReturn(Optional.of(upload));when(uploads.save(upload)).thenReturn(upload);return service.enqueueTranscode("batch195").join();}
    @Test @org.junit.jupiter.api.Timeout(20) void invalidMediaTriggersSyntheticManifestFallback() throws Exception {requireFfmpeg();java.nio.file.Path file=java.nio.file.Files.writeString(temp.resolve("invalid.txt"),"not video");assertEquals(VideoUploadStatus.READY,run(file).getStatus());verify(storage).upload(eq("media/hls/batch195/master.m3u8"),any(java.io.InputStream.class),anyLong(),eq("application/vnd.apple.mpegurl"));verify(storage).upload(eq("media/hls/batch195/stream_720p.m3u8"),any(java.io.InputStream.class),anyLong(),eq("application/vnd.apple.mpegurl"));verify(storage).upload(eq("media/dash/batch195/manifest.mpd"),any(java.io.InputStream.class),anyLong(),anyString());}
    @Test @org.junit.jupiter.api.Timeout(30) void smallImageTranscodesToHlsAndUploadsSegment() throws Exception {requireFfmpeg();org.junit.jupiter.api.Assumptions.assumeTrue(Boolean.getBoolean("olp.test.realTranscode"),"Opt in with -Dolp.test.realTranscode=true for real encoding");byte[] header="P6\n16 16\n255\n".getBytes(java.nio.charset.StandardCharsets.US_ASCII);byte[] ppm=Arrays.copyOf(header,header.length+16*16*3);java.nio.file.Path file=java.nio.file.Files.write(temp.resolve("frame.ppm"),ppm);assertEquals(VideoUploadStatus.READY,run(file).getStatus());verify(storage).upload(eq("media/hls/batch195/master.m3u8"),any(java.io.InputStream.class),anyLong(),eq("application/vnd.apple.mpegurl"));verify(storage).upload(eq("media/hls/batch195/segment_000.ts"),any(java.io.InputStream.class),anyLong(),eq("video/MP2T"));verify(storage).upload(eq("media/dash/batch195/manifest.mpd"),any(java.io.InputStream.class),anyLong(),anyString());}

}
