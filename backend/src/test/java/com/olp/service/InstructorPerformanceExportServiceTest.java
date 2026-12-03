package com.olp.service;

import com.olp.dto.PerformanceExportRequest;
import com.olp.entity.*;
import com.olp.exception.*;
import com.olp.repository.*;
import com.olp.service.storage.ObjectStorageService;
import org.junit.jupiter.api.*;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class InstructorPerformanceExportServiceTest {
    CourseRepository courses = mock(CourseRepository.class);
    CourseInstructorRepository co = mock(CourseInstructorRepository.class);
    QuizRepository quizzes = mock(QuizRepository.class);
    ExamRepository exams = mock(ExamRepository.class);
    QuizAttemptRepository qa = mock(QuizAttemptRepository.class);
    ExamAttemptRepository ea = mock(ExamAttemptRepository.class);
    EnrollmentRepository enrollments = mock(EnrollmentRepository.class);
    PerformanceExportLogRepository logs = mock(PerformanceExportLogRepository.class);
    PerformanceExportWorker worker = mock(PerformanceExportWorker.class);
    ObjectStorageService storage = mock(ObjectStorageService.class);
    UserRepository users = mock(UserRepository.class);
    InstructorPerformanceExportService service = new InstructorPerformanceExportService(courses, co, quizzes, exams, qa, ea, enrollments, logs, worker, storage, users);
    User owner = new User("Teacher", "teacher@example.com", "hash", "instructor", "active");
    Course course = new Course();
    @BeforeEach void setup() {
        owner.setId(1); course.setId(10); course.setTitle("Networks"); course.setInstructor(owner);
        when(courses.findById(10)).thenReturn(Optional.of(course));
        when(logs.save(any(PerformanceExportLog.class))).thenAnswer(i -> i.getArgument(0));
    }
    PerformanceExportRequest asyncRequest() { var r = new PerformanceExportRequest(); r.setForceAsync(true); return r; }
    PerformanceExportLog job(String status, String format, String key) {
        var log = new PerformanceExportLog(); log.setJobId("job"); log.setCourse(course); log.setRequestedBy(owner); log.setStatus(status); log.setFormat(format); log.setStorageKey(key); log.setFileName("report."+format.toLowerCase(Locale.ROOT));
        when(logs.findByJobIdWithDetails("job")).thenReturn(Optional.of(log)); return log;
    }
    @Test void resolvePrincipalAndEmail() {
        assertSame(owner, service.resolveUser(new UsernamePasswordAuthenticationToken(owner, null)));
        when(users.findByEmail(owner.getEmail())).thenReturn(Optional.of(owner));
        assertSame(owner, service.resolveUser(new UsernamePasswordAuthenticationToken(owner.getEmail(), null)));
        assertThrows(InvalidCredentialsException.class, () -> service.resolveUser(null));
        assertThrows(InvalidCredentialsException.class, () -> service.resolveUser(new UsernamePasswordAuthenticationToken("missing", null)));
    }
    @Test void rejectsUnauthorizedAndMissingCourse() {
        var student = new User("Student", "s@example.com", "hash", "student", "active"); student.setId(2);
        assertThrows(AccessDeniedException.class, () -> service.requestExport(student, 10, null));
        assertThrows(InvalidCredentialsException.class, () -> service.requestExport(null, 10, null));
        assertThrows(IllegalArgumentException.class, () -> service.requestExport(owner, null, null));
        assertThrows(ResourceNotFoundException.class, () -> service.requestExport(owner, 99, null));
        var other = new User("Other", "o@example.com", "hash", "instructor", "active"); other.setId(3);
        assertThrows(AccessDeniedException.class, () -> service.requestExport(other, 10, null));
        verifyNoInteractions(worker);
    }
    @Test void forcedAsyncNormalizesAndClampsOptions() {
        var req = asyncRequest(); req.setFormat(" pdf "); req.setAssessmentType(" quiz "); req.setTopNMissedTopics(500); req.setPublishedOnly(false); req.setIncludeCompletionMetrics(false); req.setIncludeMissedTopics(false); req.setStartDate("2026-01-01"); req.setEndDate("2026-01-02");
        var result = service.executeOrQueueExport(owner,10,req);
        assertNull(result.bytes()); assertEquals("PENDING",result.job().getStatus()); assertEquals("ASYNC",result.job().getExecutionMode()); assertEquals("PDF",result.job().getFormat()); assertEquals("QUIZ",result.job().getAssessmentType());
        assertEquals(LocalDateTime.parse("2026-01-01T00:00:00"),result.job().getStartDate()); assertEquals(999999999,result.job().getEndDate().getNano());
        assertFalse(result.job().isPublishedOnly()); assertFalse(result.job().isIncludeCompletionMetrics());
        verify(worker).processExportJobAsync(result.job().getJobId(),100);
    }
    @Test void synchronousDefaultRequestReturnsArtifact() {
        byte[] bytes = {1,2,3};
        when(worker.executeExportJob(any(PerformanceExportLog.class),same(owner),anyInt())).thenAnswer(i -> { PerformanceExportLog log = i.getArgument(0); log.setStatus("COMPLETED"); log.setFileName("report.csv"); return new PerformanceExportWorker.GeneratedExportArtifact(bytes,"text/csv; charset=UTF-8",log); });
        var result = service.executeOrQueueExport(owner,10,null);
        assertArrayEquals(bytes,result.bytes()); assertEquals("report.csv",result.fileName()); assertEquals("SYNC",result.job().getExecutionMode()); assertEquals("ALL",result.job().getAssessmentType()); assertTrue(result.job().isPublishedOnly());
        verify(worker,never()).processExportJobAsync(anyString(),anyInt());
    }
    @Test void thresholdQueuesAndDefersUntilCommit() {
        when(qa.countAttemptsForPerformanceExport(10,null,true,null,null)).thenReturn(250L);
        TransactionSynchronizationManager.initSynchronization();
        try {
            var result = service.requestExport(owner,10,null);
            assertEquals("ASYNC",result.getExecutionMode()); verifyNoInteractions(worker);
            TransactionSynchronizationManager.getSynchronizations().forEach(s -> s.afterCommit());
            verify(worker).processExportJobAsync(result.getJobId(),InstructorMissedTopicsService.DEFAULT_TOP_N);
        } finally { TransactionSynchronizationManager.clearSynchronization(); }
    }
    @Test void invalidRequestOptionsRejected() {
        var req = asyncRequest(); req.setFormat("xlsx"); assertThrows(IllegalArgumentException.class, () -> service.requestExport(owner,10,req));
        req.setFormat("CSV"); req.setAssessmentType("OTHER"); assertThrows(IllegalArgumentException.class, () -> service.requestExport(owner,10,req));
        req.setAssessmentType("ALL"); req.setAssessmentId(7); assertThrows(IllegalArgumentException.class, () -> service.requestExport(owner,10,req));
        req.setAssessmentId(null); req.setStartDate("bad"); assertThrows(IllegalArgumentException.class, () -> service.requestExport(owner,10,req));
        req.setStartDate("2026-02-02T10:00:00"); req.setEndDate("2026-02-01"); assertThrows(IllegalArgumentException.class, () -> service.requestExport(owner,10,req));
        verifyNoInteractions(worker);
    }
    @Test void assessmentMustBelongToCourse() {
        var req = asyncRequest(); req.setAssessmentType("QUIZ"); req.setAssessmentId(7);
        assertThrows(ResourceNotFoundException.class, () -> service.requestExport(owner,10,req));
        var quiz = new Quiz(); when(quizzes.findById(7)).thenReturn(Optional.of(quiz));
        assertThrows(AccessDeniedException.class, () -> service.requestExport(owner,10,req));
        quiz.setCourse(course); assertEquals("QUIZ",service.requestExport(owner,10,req).getAssessmentType());
        req.setAssessmentType("EXAM"); assertThrows(ResourceNotFoundException.class, () -> service.requestExport(owner,10,req));
        var exam = new Exam(); when(exams.findById(7)).thenReturn(Optional.of(exam));
        assertThrows(AccessDeniedException.class, () -> service.requestExport(owner,10,req));
        exam.setCourse(course); assertEquals("EXAM",service.requestExport(owner,10,req).getAssessmentType());
    }
    @Test void downloadAndListAudit() {
        var log = job("COMPLETED","PDF","file"); log.setDownloadedCount(null);
        when(storage.loadAsResource("file")).thenReturn(new ByteArrayResource(new byte[]{4,5}));
        var result = service.downloadExportJob(owner," job "); assertArrayEquals(new byte[]{4,5},result.bytes()); assertEquals("application/pdf",result.contentType()); assertEquals(1,log.getDownloadedCount()); assertNotNull(log.getLastDownloadedAt());
        log.setFormat("CSV"); assertEquals("text/csv; charset=UTF-8",service.downloadExportJob(owner,"job").contentType()); assertEquals(2,log.getDownloadedCount());
        when(logs.findByCourseIdOrderByRequestedAtDesc(10)).thenReturn(List.of(log));
        assertEquals("job",service.getCourseExportLogs(owner,10).get(0).getJobId()); assertEquals("COMPLETED",service.getExportJobStatus(owner,"job").getStatus());
    }
    @Test void downloadFailures() throws Exception {
        assertThrows(IllegalArgumentException.class, () -> service.getExportJobStatus(owner," "));
        assertThrows(ResourceNotFoundException.class, () -> service.getExportJobStatus(owner,"absent"));
        var log = job("PENDING","CSV",null);
        assertThrows(IllegalStateException.class, () -> service.downloadExportJob(owner,"job"));
        log.setStatus("COMPLETED"); assertThrows(ResourceNotFoundException.class, () -> service.downloadExportJob(owner,"job"));
        log.setStorageKey(" "); assertThrows(ResourceNotFoundException.class, () -> service.downloadExportJob(owner,"job"));
        log.setStorageKey("file"); Resource resource = mock(Resource.class); when(storage.loadAsResource("file")).thenReturn(resource); when(resource.getContentAsByteArray()).thenThrow(new IOException("broken"));
        assertThrows(IllegalStateException.class, () -> service.downloadExportJob(owner,"job")); assertEquals(0,log.getDownloadedCount());
    }
}
