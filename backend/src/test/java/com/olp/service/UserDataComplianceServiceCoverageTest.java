package com.olp.service;

import com.olp.dto.SelfServiceDataExportResponse;
import com.olp.entity.Course;
import com.olp.entity.Enrollment;
import com.olp.entity.Payment;
import com.olp.entity.User;
import com.olp.exception.InvalidCredentialsException;
import com.olp.exception.ResourceNotFoundException;
import com.olp.repository.EnrollmentRepository;
import com.olp.repository.PaymentRepository;
import com.olp.repository.UserRepository;
import com.olp.security.UserSecurityIdentityCache;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class UserDataComplianceServiceCoverageTest {

    private final UserRepository userRepo = mock(UserRepository.class);
    private final EnrollmentRepository enrollmentRepo = mock(EnrollmentRepository.class);
    private final PaymentRepository paymentRepo = mock(PaymentRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final TokenBlacklistService blacklist = mock(TokenBlacklistService.class);
    private final UserSecurityIdentityCache identityCache = mock(UserSecurityIdentityCache.class);
    private final AdminAuditService auditSvc = mock(AdminAuditService.class);

    @Test
    void exportUserDataCoversAllBranches() {
        UserDataComplianceService svc = new UserDataComplianceService(
                userRepo, enrollmentRepo, paymentRepo, encoder, null, null, null);

        User principal = new User();
        principal.setId(1);

        when(userRepo.findById(1)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> svc.exportUserData(principal));

        User dbUser = new User();
        dbUser.setId(1);
        dbUser.setName("Alice");
        dbUser.setEmail("alice@test.com");
        dbUser.setRole("student");
        dbUser.setAccountStatus("active");
        when(userRepo.findById(1)).thenReturn(Optional.of(dbUser));

        Enrollment eWithCourse = new Enrollment();
        eWithCourse.setId(10);
        Course c = new Course();
        c.setId(20);
        c.setTitle("Java");
        eWithCourse.setCourse(c);

        Enrollment eNoCourse = new Enrollment();
        eNoCourse.setId(11);
        eNoCourse.setCourse(null);

        when(enrollmentRepo.findByStudentId(1)).thenReturn(List.of(eWithCourse, eNoCourse));

        Payment p = new Payment();
        p.setOrderId("ORD-1");
        p.setAmount(BigDecimal.TEN);
        p.setCurrency("INR");
        p.setStatus("success");
        when(paymentRepo.findByStudentIdOrderByCreatedAtDesc(1)).thenReturn(List.of(p));

        SelfServiceDataExportResponse res = svc.exportUserData(principal);
        assertEquals(2, res.getEnrollments().size());
        assertEquals(1, res.getPayments().size());
    }

    @Test
    void eraseUserAccountCoversAllBranches() {
        UserDataComplianceService withAll = new UserDataComplianceService(
                userRepo, enrollmentRepo, paymentRepo, encoder, blacklist, identityCache, auditSvc);
        UserDataComplianceService minimal = new UserDataComplianceService(
                userRepo, enrollmentRepo, paymentRepo, encoder, null, null, null);

        User principal = new User();
        principal.setId(1);

        when(userRepo.findById(1)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> withAll.eraseUserAccount(principal, "pw", "Bearer tok"));

        User dbUser = new User();
        dbUser.setId(1);
        dbUser.setPasswordHash("hash");
        when(userRepo.findById(1)).thenReturn(Optional.of(dbUser));
        when(encoder.matches("wrong", "hash")).thenReturn(false);
        when(encoder.matches(eq("pw"), anyString())).thenReturn(true);
        when(encoder.encode(anyString())).thenReturn("newHash");

        assertThrows(InvalidCredentialsException.class, () -> withAll.eraseUserAccount(principal, null, null));
        assertThrows(InvalidCredentialsException.class, () -> withAll.eraseUserAccount(principal, "   ", null));
        assertThrows(InvalidCredentialsException.class, () -> withAll.eraseUserAccount(principal, "wrong", null));

        // 1) withAll + valid Bearer token
        Map<String, Object> r1 = withAll.eraseUserAccount(principal, "pw", "Bearer jwt-token");
        assertEquals("ERASED", r1.get("status"));
        verify(blacklist).blacklistToken("jwt-token");
        verify(identityCache).invalidate(1);
        verify(auditSvc).recordLog(eq(dbUser), eq("USER_RIGHT_TO_ERASURE"), anyString(), eq("1"), anyString(), anyString(), isNull(), eq("ANONYMIZED"), isNull());

        // 2) bearerToken variations: null, non-Bearer, empty after Bearer
        minimal.eraseUserAccount(principal, "pw", null);
        minimal.eraseUserAccount(principal, "pw", "Basic abc");
        minimal.eraseUserAccount(principal, "pw", "Bearer   ");
    }
}
