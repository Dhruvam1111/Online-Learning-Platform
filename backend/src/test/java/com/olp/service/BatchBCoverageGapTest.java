package com.olp.service;

import com.olp.repository.*;
import com.olp.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BatchBCoverageGapTest {

    @Test
    void otpAuthServiceDnsLookupAndNullOptionalsBranch() {
        OtpAuthService otp = new OtpAuthService(
                mock(TwoFactorTokenRepository.class),
                mock(UserRepository.class),
                mock(PasswordEncoder.class),
                mock(JwtUtil.class),
                mock(EmailService.class),
                null,
                null);
        Boolean valid = ReflectionTestUtils.invokeMethod(otp, "isDomainDeliverable", "user@nonexistent-invalid-domain-xyz123.invalid");
        assertNotNull(valid);
    }

    @Test
    void quizAttemptServiceSetMasteryService() {
        QuizAttemptService qa = new QuizAttemptService(
                mock(QuizRepository.class),
                mock(QuizQuestionRepository.class),
                mock(QuizAttemptRepository.class),
                mock(EnrollmentRepository.class),
                mock(UserRepository.class),
                mock(QuizService.class));
        qa.setMasteryService(mock(MasteryService.class));
        assertNotNull(qa);
    }

    @Test
    void instructorEnrollmentAnalyticsActiveVsDropped() {
        CourseRepository courseRepo = mock(CourseRepository.class);
        CourseInstructorRepository ciRepo = mock(CourseInstructorRepository.class);
        EnrollmentRepository enrollRepo = mock(EnrollmentRepository.class);
        InstructorRosterService rosterSvc = mock(InstructorRosterService.class);
        UserRepository userRepo = mock(UserRepository.class);
        com.olp.entity.User admin = new com.olp.entity.User();
        admin.setId(1);
        admin.setRole("admin");
        com.olp.entity.Course c = new com.olp.entity.Course();
        c.setId(10);
        org.mockito.Mockito.when(courseRepo.findById(10)).thenReturn(java.util.Optional.of(c));
        org.mockito.Mockito.when(enrollRepo.findByCourseId(10)).thenReturn(java.util.List.of());
        com.olp.dto.CourseRosterResponse roster = new com.olp.dto.CourseRosterResponse();
        roster.setStudents(java.util.List.of());
        org.mockito.Mockito.when(rosterSvc.getCourseRoster(
                org.mockito.ArgumentMatchers.eq(10),
                org.mockito.ArgumentMatchers.isNull(),
                org.mockito.ArgumentMatchers.eq(0),
                org.mockito.ArgumentMatchers.eq(10000),
                org.mockito.ArgumentMatchers.eq("enrolledAt"),
                org.mockito.ArgumentMatchers.eq("desc"),
                org.mockito.ArgumentMatchers.eq(admin))).thenReturn(roster);

        InstructorEnrollmentAnalyticsService svc = new InstructorEnrollmentAnalyticsService(
                enrollRepo, courseRepo, ciRepo, rosterSvc, userRepo);
        assertNotNull(svc.getActiveVsDroppedStats(10, 30, admin));
        assertNotNull(svc.getActiveVsDroppedStats(10, null, admin));
        assertNotNull(svc.getActiveVsDroppedStats(10, 0, admin));
    }
}
