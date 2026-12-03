package com.olp.controller;

import com.olp.dto.UpiQrResponse;
import com.olp.service.UpiQrCodeService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import java.util.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UpiQrControllerCoverageTest {
    private final UpiQrCodeService service = mock(UpiQrCodeService.class);
    private final UpiQrController controller = new UpiQrController(service);

    @Test void detailsReturnsGeneratedPayload() {
        UpiQrResponse dto = new UpiQrResponse();
        dto.setOrderId("order-1");
        when(service.generateUpiQr("order-1")).thenReturn(dto);
        var response = controller.getUpiQrDetails("order-1");
        assertEquals(200, response.getStatusCode().value());
        assertSame(dto, response.getBody());
        verify(service).generateUpiQr("order-1");
    }
    @Test void imageReturnsBytesAndInlineFilename() {
        byte[] bytes = {1, 2, 3};
        when(service.getQrPngBytes("order-2")).thenReturn(bytes);
        var response = controller.getQrImage("order-2");
        assertEquals(200, response.getStatusCode().value());
        assertArrayEquals(bytes, response.getBody());
        assertEquals("inline; filename=\"upi-qr-order-2.png\"", response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION));
        verify(service).getQrPngBytes("order-2");
    }
    @Test void portalReturnsGeneratedHtml() {
        String html = "<html>Scan and pay</html>";
        when(service.generateScanAndPayPortalHtml("order-3")).thenReturn(html);
        var response = controller.getScanAndPayPortal("order-3");
        assertEquals(200, response.getStatusCode().value());
        assertEquals(html, response.getBody());
        verify(service).generateScanAndPayPortalHtml("order-3");
    }
}
