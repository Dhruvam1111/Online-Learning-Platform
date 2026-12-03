package com.olp.controller;

import com.olp.dto.*;
import com.olp.entity.User;
import com.olp.service.InstructorPerformanceExportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.olp.service.InstructorPerformanceExportService.ExportDownloadPayload;
class InstructorPerformanceExportControllerCoverageTest {
    private final InstructorPerformanceExportService service = mock(InstructorPerformanceExportService.class);
    private final InstructorPerformanceExportController controller = new InstructorPerformanceExportController(service);
    private final User user = mock(User.class);
    private final Authentication auth = mock(Authentication.class);
    @BeforeEach void setUp() { when(service.resolveUser(auth)).thenReturn(user); }
    @Test void syncCompleted() {
        var request = new PerformanceExportRequest();
        var job = new PerformanceExportJobResponse();
        job.setExecutionMode("SYNC");
        job.setStatus("COMPLETED");
        when(service.requestExport(user, 7, request)).thenReturn(job);
        var response = controller.createExportJob(7, request, auth);
        assertEquals(200, response.getStatusCode().value());
        assertSame(job, response.getBody());
        verify(service).requestExport(user, 7, request);
    }
    @Test void asyncPending() {
        var request = new PerformanceExportRequest();
        var job = new PerformanceExportJobResponse();
        job.setExecutionMode("ASYNC");
        job.setStatus("PENDING");
        when(service.requestExport(user, 7, request)).thenReturn(job);
        var response = controller.createExportJob(7, request, auth);
        assertEquals(202, response.getStatusCode().value());
        assertSame(job, response.getBody());
        verify(service).requestExport(user, 7, request);
    }
    @Test void asyncCompleted() {
        var request = new PerformanceExportRequest();
        var job = new PerformanceExportJobResponse();
        job.setExecutionMode("ASYNC");
        job.setStatus("COMPLETED");
        when(service.requestExport(user, 7, request)).thenReturn(job);
        var response = controller.createExportJob(7, request, auth);
        assertEquals(200, response.getStatusCode().value());
        assertSame(job, response.getBody());
        verify(service).requestExport(user, 7, request);
    }
    @Test void listJobs() {
        List<PerformanceExportJobResponse> expected = List.of(new PerformanceExportJobResponse());
        when(service.getCourseExportLogs(user, 7)).thenReturn(expected);
        var response = controller.listCourseExportLogs(7, auth);
        assertEquals(200, response.getStatusCode().value());
        assertEquals(expected, response.getBody());
        verify(service).getCourseExportLogs(user, 7);
    }
    @Test void jobStatus() {
        PerformanceExportJobResponse expected = mock(PerformanceExportJobResponse.class);
        when(service.getExportJobStatus(user, "job-1")).thenReturn(expected);
        var response = controller.getExportJobStatus("job-1", auth);
        assertEquals(200, response.getStatusCode().value());
        assertSame(expected, response.getBody());
        verify(service).getExportJobStatus(user, "job-1");
    }
    @Test void directQueued() {
        var job = new PerformanceExportJobResponse();
        when(service.executeOrQueueExport(eq(user), eq(7), any(PerformanceExportRequest.class)))
            .thenReturn(new ExportDownloadPayload(null, null, null, job));
        var response = controller.directExportDownload(7, "CSV", "ALL", null, null, null, true, true, true, 10, true, auth);
        assertEquals(202, response.getStatusCode().value());
        assertSame(job, response.getBody());
        var captor = org.mockito.ArgumentCaptor.forClass(PerformanceExportRequest.class);
        verify(service).executeOrQueueExport(eq(user), eq(7), captor.capture());
        assertEquals("CSV", captor.getValue().getFormat());
        assertEquals("ALL", captor.getValue().getAssessmentType());
    }
    @Test void directFileWithJobId() {
        byte[] bytes = {1, 2, 3};
        var job = new PerformanceExportJobResponse();
        job.setJobId("job-1");
        when(service.executeOrQueueExport(eq(user), eq(7), any(PerformanceExportRequest.class)))
            .thenReturn(new ExportDownloadPayload(bytes, "text/csv", "report.csv", job));
        var response = controller.directExportDownload(7, "CSV", "ALL", null, null, null, true, true, true, 10, false, auth);
        assertEquals(200, response.getStatusCode().value());
        assertArrayEquals(bytes, (byte[]) response.getBody());
        assertEquals("report.csv", response.getHeaders().getContentDisposition().getFilename());
        assertEquals(3L, response.getHeaders().getContentLength());
        assertEquals("job-1", response.getHeaders().getFirst("X-Export-Job-Id"));
    }
    @Test void downloadWithoutJob() {
        byte[] bytes = {1, 2};
        when(service.downloadExportJob(user, "job-2"))
            .thenReturn(new ExportDownloadPayload(bytes, "application/pdf", "report.pdf", null));
        var response = controller.downloadExportJob("job-2", auth);
        assertEquals(200, response.getStatusCode().value());
        assertArrayEquals(bytes, response.getBody());
        assertEquals(MediaType.APPLICATION_PDF, response.getHeaders().getContentType());
        assertNull(response.getHeaders().getFirst("X-Export-Job-Id"));
    }
    @Test void downloadWithoutJobId() {
        byte[] bytes = {1, 2};
        when(service.downloadExportJob(user, "job-2"))
            .thenReturn(new ExportDownloadPayload(bytes, "application/pdf", "report.pdf", new PerformanceExportJobResponse()));
        var response = controller.downloadExportJob("job-2", auth);
        assertEquals(200, response.getStatusCode().value());
        assertArrayEquals(bytes, response.getBody());
        assertEquals(MediaType.APPLICATION_PDF, response.getHeaders().getContentType());
        assertNull(response.getHeaders().getFirst("X-Export-Job-Id"));
    }

}
