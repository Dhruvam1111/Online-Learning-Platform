package com.olp.service;

import com.olp.dto.NotificationPayload;
import com.olp.entity.*;
import com.olp.repository.*;
import com.olp.service.storage.ObjectStorageService;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class PerformanceExportWorkerTest {
    PerformanceExportLogRepository logs = mock(PerformanceExportLogRepository.class);
    QuizAttemptRepository quizzes = mock(QuizAttemptRepository.class);
    ExamAttemptRepository exams = mock(ExamAttemptRepository.class);
    InstructorRosterService roster = mock(InstructorRosterService.class);
    InstructorMissedTopicsService missed = mock(InstructorMissedTopicsService.class);
    PerformanceReportRenderer renderer = mock(PerformanceReportRenderer.class);
    ObjectStorageService storage = mock(ObjectStorageService.class);
    NotificationService notifications = mock(NotificationService.class);
    PerformanceExportWorker worker = new PerformanceExportWorker(logs,quizzes,exams,roster,missed,renderer,storage,notifications);
    User teacher = new User("Teacher","t@example.com","hash","instructor","active");
    User student = new User("Student","s@example.com","hash","student","active");
    PerformanceExportLog log = new PerformanceExportLog();
    @BeforeEach void setup() {
        teacher.setId(1); student.setId(2); Course course = new Course(); course.setId(10); course.setTitle("Networks");
        log.setCourse(course); log.setJobId("job"); log.setRequestedBy(teacher); log.setFormat("CSV"); log.setAssessmentType("ALL"); log.setIncludeCompletionMetrics(false); log.setIncludeMissedTopics(false);
        when(logs.save(any(PerformanceExportLog.class))).thenAnswer(i -> i.getArgument(0));
        when(logs.findByJobIdWithDetails("job")).thenReturn(Optional.of(log));
        when(renderer.renderCsv(any())).thenReturn(new byte[]{1,2,3}); when(renderer.renderPdf(any())).thenReturn(new byte[]{4,5});
    }
    QuizAttempt quizAttempt(Quiz quiz, BigDecimal score, Integer number) { var a=new QuizAttempt(); a.setQuiz(quiz); a.setStudent(student); a.setObtainedMarks(score); a.setAttemptNumber(number); a.setStatus(null); return a; }
    ExamAttempt examAttempt(Exam exam, BigDecimal score, BigDecimal max) { var a=new ExamAttempt(); a.setExam(exam); a.setStudent(student); a.setObtainedMarks(score); a.setTotalMarks(max); a.setAttemptNumber(null); a.setStatus(null); return a; }
    @Test void csvExportAggregatesQuizAndExamAttempts() {
        Quiz q = new Quiz(); q.setId(20); q.setTitle("Quiz"); q.setTotalMarks(BigDecimal.valueOf(50)); q.setPassingMarks(BigDecimal.valueOf(20));
        Quiz q2 = new Quiz(); q2.setId(21); q2.setTitle("Default marks"); q2.setTotalMarks(BigDecimal.ZERO); q2.setPassingMarks(null);
        Exam e = new Exam(); e.setId(30); e.setTitle("Exam"); e.setMaxMarks(BigDecimal.valueOf(80)); e.setPassingMarks(null);
        when(quizzes.findAttemptsForPerformanceExport(10,null,true,null,null)).thenReturn(List.of(quizAttempt(q,BigDecimal.valueOf(40),1),quizAttempt(q,BigDecimal.TEN,2),quizAttempt(q,null,null),quizAttempt(q2,BigDecimal.valueOf(60),1)));
        when(exams.findAttemptsForPerformanceExport(10,null,true,null,null)).thenReturn(List.of(examAttempt(e,BigDecimal.valueOf(60),BigDecimal.valueOf(100)),examAttempt(e,BigDecimal.TEN,BigDecimal.ZERO),examAttempt(e,null,null)));
        var result = worker.executeExportJob(log,teacher,5);
        assertArrayEquals(new byte[]{1,2,3},result.bytes()); assertEquals("COMPLETED",log.getStatus()); assertEquals(10,log.getRowCount()); assertEquals(3L,log.getFileSizeBytes()); assertEquals(64,log.getSha256Checksum().length()); assertNotNull(log.getCompletedAt());
        assertEquals("exports/performance/course-10/job.csv",log.getStorageKey());
        verify(storage).upload(eq(log.getStorageKey()),any(InputStream.class),eq(3L),eq("text/csv; charset=UTF-8"));
        ArgumentCaptor<PerformanceReportRenderer.PerformanceReportData> data = ArgumentCaptor.forClass(PerformanceReportRenderer.PerformanceReportData.class); verify(renderer).renderCsv(data.capture());
        assertEquals(7,data.getValue().getStudentAttempts().size()); assertEquals(3,data.getValue().getAssessmentSummaries().size());
        var summary = data.getValue().getAssessmentSummaries().get(0); assertEquals(40.0,summary.getHighestMarks(),0.001); assertEquals(0.0,summary.getLowestMarks(),0.001); assertEquals(3,summary.getAttemptCount());
    }
    @Test void pdfExportUsesExamFilterAndFallbackActor() {
        log.setFormat("PDF"); log.setAssessmentType("EXAM"); log.setAssessmentId(30); log.setPublishedOnly(false); log.setIncludeCompletionMetrics(true); log.setIncludeMissedTopics(true);
        when(exams.findAttemptsForPerformanceExport(10,30,false,null,null)).thenReturn(List.of());
        var result=worker.executeExportJob(log,null,5); assertEquals("application/pdf",result.contentType()); assertArrayEquals(new byte[]{4,5},result.bytes()); assertTrue(log.getFileName().endsWith(".pdf")); assertEquals(0,log.getRowCount());
        verifyNoInteractions(quizzes); verify(roster).getRosterSummary(10,null); verify(missed).getMissedTopicsAnalytics(null,10,5,"EXAM",30,null,null,false,null,null);
        var data=ArgumentCaptor.forClass(PerformanceReportRenderer.PerformanceReportData.class); verify(renderer).renderPdf(data.capture()); assertEquals("Instructor",data.getValue().getGeneratedByName());
    }
    @Test void asyncSuccessNotifiesInstructor() {
        worker.processExportJobAsync("job",5); assertEquals("COMPLETED",log.getStatus()); verify(notifications).notify(eq(teacher),eq("PERFORMANCE_EXPORT_READY"),any(NotificationPayload.class));
    }
    @Test void asyncUnknownJobDoesNothing() { worker.processExportJobAsync("unknown",5); verifyNoInteractions(renderer,storage,notifications); }
    @Test void asyncFailureStoresMessage() { when(renderer.renderCsv(any())).thenThrow(new IllegalStateException("render failed")); worker.processExportJobAsync("job",5); assertEquals("FAILED",log.getStatus()); assertEquals("render failed",log.getErrorMessage()); assertNotNull(log.getCompletedAt()); verifyNoInteractions(notifications); }
    @Test void asyncFailureWithoutMessageUsesFallback() { when(renderer.renderCsv(any())).thenThrow(new IllegalStateException()); worker.processExportJobAsync("job",5); assertEquals("Export generation failed",log.getErrorMessage()); }
    @Test void asyncWithoutRequesterSkipsNotification() { log.setRequestedBy(null); worker.processExportJobAsync("job",5); assertEquals("COMPLETED",log.getStatus()); verifyNoInteractions(notifications); }
    @Test void notificationFailureDoesNotInvalidateExport() { doThrow(new RuntimeException("notification failure")).when(notifications).notify(eq(teacher),eq("PERFORMANCE_EXPORT_READY"),any(NotificationPayload.class)); worker.processExportJobAsync("job",5); assertEquals("COMPLETED",log.getStatus()); }
}
