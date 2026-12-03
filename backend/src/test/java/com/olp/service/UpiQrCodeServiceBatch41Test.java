package com.olp.service;

import com.olp.entity.*;
import com.olp.repository.*;
import org.junit.jupiter.api.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class UpiQrCodeServiceBatch41Test {
    private final PaymentRepository repo = mock(PaymentRepository.class);
    private final UpiQrCodeService service = new UpiQrCodeService(repo);
    private final Payment payment = new Payment();
    private final User owner = new User();
    @BeforeEach void setup() {
        SecurityContextHolder.clearContext(); owner.setId(7); owner.setEmail("owner@example.com"); owner.setRole("student");
        Course c = new Course(); c.setTitle("Java");
        payment.setStudent(owner); payment.setCourse(c); payment.setOrderId("test-order"); payment.setAmount(new BigDecimal("25.00")); payment.setCreatedAt(LocalDateTime.now());
        when(repo.findByOrderId("test-order")).thenReturn(Optional.of(payment));
    }
    @AfterEach void clear() { SecurityContextHolder.clearContext(); }
    private void auth(Object principal, String role) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(principal, null, List.of(new SimpleGrantedAuthority(role))));
    }
    @Test void rejectsDifferentStudentByIdAndEmail() {
        User other = new User(); other.setId(8); other.setEmail("other@example.com"); other.setRole("student"); auth(other,"ROLE_student");
        assertThrows(AccessDeniedException.class, () -> service.generateUpiQr("test-order"));
    }
    @Test void ownerByEmailAndNameCanAccess() {
        User sameEmail = new User(); sameEmail.setEmail("OWNER@example.com"); sameEmail.setRole("student"); auth(sameEmail,"ROLE_student");
        assertTrue(service.generateUpiQr("test-order").getUpiUri().contains("am=25.00"));
        auth("owner@example.com","ROLE_student"); assertNotNull(service.generateUpiQr("test-order"));
    }
    @Test void deniesWrongPrincipalName() {
        auth("other@example.com","ROLE_student"); assertThrows(AccessDeniedException.class, () -> service.generateUpiQr("test-order"));
    }
    @Test void bothAdminAuthorityFormatsCanAccess() {
        for(String role : List.of("ROLE_admin", "admin")) { auth("admin@example.com",role); assertNotNull(service.generateUpiQr("test-order")); }
    }
    @Test void ownerCanDownloadValidPng() throws Exception {
        auth(owner,"ROLE_student"); byte[] png = service.getQrPngBytes("test-order");
        var image = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(png)); assertNotNull(image); assertEquals(400,image.getWidth()); assertEquals(400,image.getHeight());
    }
    @Test void blankAndNullFrontendUrlsUseFallback() {
        for (String url : Arrays.asList(null,"   ")) { service.setFrontendUrl(url); assertTrue(service.generateScanAndPayPortalHtml("test-order").contains("http://localhost:3000/#dashboard")); }
    }

}
