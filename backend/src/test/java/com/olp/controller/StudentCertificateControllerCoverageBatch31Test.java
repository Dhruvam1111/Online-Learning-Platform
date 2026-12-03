package com.olp.controller;

import com.olp.dto.*;
import com.olp.dto.StudentExamDtos.*;
import com.olp.dto.PaymentSimulationDtos.*;
import com.olp.entity.User;
import com.olp.entity.Coupon;
import com.olp.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.mock.web.MockMultipartFile;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StudentCertificateControllerCoverageBatch31Test {
    private final CourseCompletionService service = mock(CourseCompletionService.class);
    private final StudentCertificateController controller = new StudentCertificateController(service);
    private final User user = mock(User.class);
    private Authentication auth() {
        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(user);
        return auth;
    }
    private Authentication invalidAuth() {
        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn("anonymous");
        return auth;
    }

    @Test void rejectsMissingAndInvalidAuthentication() {
        assertEquals(401, assertThrows(ResponseStatusException.class, () -> controller.getMyCertificates(null)).getStatusCode().value());
        assertEquals(401, assertThrows(ResponseStatusException.class, () -> controller.getMyCertificates(invalidAuth())).getStatusCode().value());
        verifyNoInteractions(service);
    }
    @Test void listsCertificates() {
        var rows = List.of(mock(CertificateResponse.class));
        when(service.getStudentCertificates(user)).thenReturn(rows);
        var result = controller.getMyCertificates(auth());
        assertEquals(200, result.getStatusCode().value());
        assertSame(rows, result.getBody());
    }
    @Test void readsCertificate() {
        var certificate = mock(CertificateResponse.class);
        when(service.getStudentCertificate(user, 8)).thenReturn(certificate);
        assertSame(certificate, controller.getCertificateDetails(8, auth()).getBody());
    }
    @Test void claimsCertificate() {
        when(user.getId()).thenReturn(3);
        var certificate = mock(CertificateResponse.class);
        when(service.issueCertificate(3, 8)).thenReturn(certificate);
        var result = controller.claimCertificate(8, auth());
        assertEquals(201, result.getStatusCode().value());
        assertSame(certificate, result.getBody());
    }
    @Test void returnsCompletionStatus() {
        var expected = mock(CompletionEvaluationResult.class);
        when(service.getStudentCompletionStatus(user, 8)).thenReturn(expected);
        assertSame(expected, controller.getCompletionStatus(8, auth()).getBody());
    }

}
