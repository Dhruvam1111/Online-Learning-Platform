package com.olp.controller;

import com.olp.dto.*;
import com.olp.entity.User;
import com.olp.service.InstructorPayoutStatementService;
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
import com.olp.service.InstructorPayoutStatementService.StatementPdfDownload;
class InstructorPayoutStatementControllerCoverageTest {
    private final InstructorPayoutStatementService service = mock(InstructorPayoutStatementService.class);
    private final InstructorPayoutStatementController controller = new InstructorPayoutStatementController(service);
    private final User user = mock(User.class);
    private final Authentication auth = mock(Authentication.class);
    @BeforeEach void setUp() { when(service.resolveUser(auth)).thenReturn(user); }
    @Test void listStatements() {
        Map<String,Object> expected = Map.of("total", 0);
        when(service.listStatements(user, 7, true, "MONTH", 0, 20)).thenReturn(expected);
        var response = controller.listStatements(7, true, "MONTH", 0, 20, auth);
        assertEquals(200, response.getStatusCode().value());
        assertEquals(expected, response.getBody());
        verify(service).listStatements(user, 7, true, "MONTH", 0, 20);
    }
    @Test void generate() {
        var request = mock(PayoutStatementGenerateRequest.class);
        PayoutStatementResponse expected = mock(PayoutStatementResponse.class);
        when(service.generateStatement(user, request)).thenReturn(expected);
        var response = controller.generateStatement(request, auth);
        assertEquals(201, response.getStatusCode().value());
        assertSame(expected, response.getBody());
        verify(service).generateStatement(user, request);
    }
    @Test void getStatement() {
        PayoutStatementResponse expected = mock(PayoutStatementResponse.class);
        when(service.getStatement(user, 9)).thenReturn(expected);
        var response = controller.getStatement(9, auth);
        assertEquals(200, response.getStatusCode().value());
        assertSame(expected, response.getBody());
        verify(service).getStatement(user, 9);
    }
    @Test void versions() {
        List<PayoutStatementResponse> expected = List.of(mock(PayoutStatementResponse.class));
        when(service.getStatementVersions(user, 9)).thenReturn(expected);
        var response = controller.getStatementVersions(9, auth);
        assertEquals(200, response.getStatusCode().value());
        assertEquals(expected, response.getBody());
        verify(service).getStatementVersions(user, 9);
    }
    @Test void correct() {
        var request = mock(PayoutStatementCorrectionRequest.class);
        PayoutStatementResponse expected = mock(PayoutStatementResponse.class);
        when(service.correctStatement(user, 9, request)).thenReturn(expected);
        var response = controller.correctStatement(9, request, auth);
        assertEquals(201, response.getStatusCode().value());
        assertSame(expected, response.getBody());
        verify(service).correctStatement(user, 9, request);
    }
    @Test void pdfDownload() {
        byte[] bytes = {1,2,3};
        when(service.renderStatementPdf(user, 9)).thenReturn(new StatementPdfDownload("statement.pdf", bytes, "digest"));
        var response = controller.downloadStatementPdf(9, auth);
        assertEquals(200, response.getStatusCode().value());
        assertEquals(MediaType.APPLICATION_PDF, response.getHeaders().getContentType());
        assertEquals("attachment; filename=\"statement.pdf\"", response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION));
        assertEquals("digest", response.getHeaders().getFirst("X-Statement-SHA256"));
        assertArrayEquals(bytes, response.getBody());
    }

}
