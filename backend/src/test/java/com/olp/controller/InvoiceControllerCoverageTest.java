package com.olp.controller;

import com.olp.dto.*;
import com.olp.entity.User;
import com.olp.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.ResponseEntity;
import java.util.*;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InvoiceControllerCoverageTest {
    private final InvoiceService service = mock(InvoiceService.class);
    private final InvoiceController controller = new InvoiceController(service);
    private final User user = mock(User.class);
    private final Authentication auth = new UsernamePasswordAuthenticationToken(user, null);

    @Test
    void printableInvoiceTrimsId() {
        when(service.generateInvoiceHtml(user, "order1")).thenReturn("<html>receipt</html>");
        var response = controller.getPrintableInvoice(user, " order1 ");
        assertEquals(200, response.getStatusCode().value());
        assertEquals("<html>receipt</html>", response.getBody());
    }

    @Test
    void printableInvoiceUsesEmptyIdForNull() {
        when(service.generateInvoiceHtml(user, "")).thenReturn("receipt");
        assertEquals("receipt", controller.getPrintableInvoice(user, null).getBody());
    }

    @Test
    void invoiceReturnsMetadataForTrimmedId() {
        var invoice = new InvoiceResponse();
        when(service.getInvoiceData(user, "order1")).thenReturn(invoice);
        var response = controller.getInvoice(user, " order1 ");
        assertEquals(200, response.getStatusCode().value());
        assertSame(invoice, response.getBody());
    }

    @Test
    void invoiceAcceptsNullIdAsEmpty() {
        var invoice = new InvoiceResponse();
        when(service.getInvoiceData(user, "")).thenReturn(invoice);
        assertSame(invoice, controller.getInvoice(user, null).getBody());
    }

    @Test
    void directHtmlTrimsId() {
        when(service.generateInvoiceHtml(user, "order1")).thenReturn("receipt");
        assertEquals("receipt", controller.getInvoiceHtmlDirect(user, " order1 ").getBody());
    }

    @Test
    void directHtmlAcceptsNullIdAsEmpty() {
        when(service.generateInvoiceHtml(user, "")).thenReturn("receipt");
        assertEquals("receipt", controller.getInvoiceHtmlDirect(user, null).getBody());
    }

    @Test
    void downloadHasAttachmentHeadersAndUtf8Body() {
        var invoice = new InvoiceResponse();
        invoice.setInvoiceNumber("INV-42");
        String html = "<html>₹499</html>";
        when(service.generateInvoiceHtml(user, "order1")).thenReturn(html);
        when(service.getInvoiceData(user, "order1")).thenReturn(invoice);
        var response = controller.downloadInvoice(user, " order1 ");
        assertEquals(200, response.getStatusCode().value());
        assertEquals("attachment; filename=\"Receipt-INV-42.html\"", response.getHeaders().getFirst("Content-Disposition"));
        assertEquals("text/html; charset=UTF-8", response.getHeaders().getFirst("Content-Type"));
        assertEquals("nosniff", response.getHeaders().getFirst("X-Content-Type-Options"));
        assertArrayEquals(html.getBytes(java.nio.charset.StandardCharsets.UTF_8), response.getBody());
    }

    @Test
    void downloadUsesEmptyIdForNull() {
        var invoice = new InvoiceResponse();
        invoice.setInvoiceNumber("INV-1");
        when(service.generateInvoiceHtml(user, "")).thenReturn("receipt");
        when(service.getInvoiceData(user, "")).thenReturn(invoice);
        assertArrayEquals("receipt".getBytes(java.nio.charset.StandardCharsets.UTF_8), controller.downloadInvoice(user, null).getBody());
    }
}
