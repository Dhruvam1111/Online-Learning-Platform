package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import com.olp.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UpiQrCodeServiceBatch89Test {

    private final PaymentRepository payments=mock(PaymentRepository.class);
    private final UpiQrCodeService service=new UpiQrCodeService(payments);
    @Test void missingOrderIsRejectedByBothEndpoints() {
        when(payments.findByOrderId("missing")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.generateUpiQr("missing"));
        assertThrows(ResourceNotFoundException.class, () -> service.generateScanAndPayPortalHtml("missing"));
    }
    @Test void adminPrincipalAndMatchingEmailCanAccessOrder() {
        User owner=new User(); owner.setId(1); owner.setEmail("owner@example.test");
        Payment payment=new Payment(); payment.setStudent(owner);
        User admin=new User(); admin.setRole("admin");
        assertDoesNotThrow(() -> { ReflectionTestUtils.invokeMethod(service,"assertOwnership",new UsernamePasswordAuthenticationToken(admin,null),payment); });
        User matching=new User(); matching.setId(2); matching.setRole("student"); matching.setEmail("OWNER@example.test");
        assertDoesNotThrow(() -> { ReflectionTestUtils.invokeMethod(service,"assertOwnership",new UsernamePasswordAuthenticationToken(matching,null),payment); });
    }
    @Test void invalidQrPayloadProducesRenderingError() {
        RuntimeException e=assertThrows(RuntimeException.class, () -> ReflectionTestUtils.invokeMethod(service,"renderQrPngBytes","",380,380));
        assertTrue(e.getMessage().contains("Could not generate QR code"));
    }

}
