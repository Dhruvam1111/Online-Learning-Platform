package com.olp.service;

import com.olp.dto.CertificateResponse;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class CertificatePdfServiceCoverageTest {

    @Test
    void renderCertificatePdfCoversAllBranches() {
        CertificatePdfService svc = new CertificatePdfService();

        assertThrows(IllegalArgumentException.class, () -> svc.renderCertificatePdf(null));
        CertificateResponse missingCode = new CertificateResponse();
        assertThrows(IllegalArgumentException.class, () -> svc.renderCertificatePdf(missingCode));

        // All optional fields populated + trailing slash on frontendBaseUrl
        ReflectionTestUtils.setField(svc, "frontendBaseUrl", "https://olp.example.com/");
        CertificateResponse full = new CertificateResponse();
        full.setCertificateCode("CERT-2026-01");
        full.setStudentName("Alice");
        full.setCourseTitle("Spring Boot Mastery");
        full.setIssuedAt(LocalDateTime.of(2026, 12, 3, 10, 0));
        byte[] pdf1 = svc.renderCertificatePdf(full);
        assertTrue(pdf1.length > 100);

        // Blank/null optional fields + null frontendBaseUrl
        ReflectionTestUtils.setField(svc, "frontendBaseUrl", null);
        CertificateResponse minimal = new CertificateResponse();
        minimal.setCertificateCode("CERT-2026-02");
        minimal.setStudentName("   ");
        minimal.setCourseTitle(null);
        minimal.setIssuedAt(null);
        byte[] pdf2 = svc.renderCertificatePdf(minimal);
        assertTrue(pdf2.length > 100);
    }
}
