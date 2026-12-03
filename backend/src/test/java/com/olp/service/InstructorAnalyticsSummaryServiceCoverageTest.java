package com.olp.service;

import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.exception.InvalidCredentialsException;
import com.olp.exception.ResourceNotFoundException;
import com.olp.repository.*;
import com.olp.service.InstructorAiProvider.PerformanceSummaryResult;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.TestingAuthenticationToken;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class InstructorAnalyticsSummaryServiceCoverageTest {

    private final InstructorMissedTopicsService missedSvc = mock(InstructorMissedTopicsService.class);
    private final InstructorAiProvider aiProvider = mock(InstructorAiProvider.class);
    private final CourseRepository courseRepo = mock(CourseRepository.class);
    private final CourseInstructorRepository ciRepo = mock(CourseInstructorRepository.class);
    private final EnrollmentRepository enrollmentRepo = mock(EnrollmentRepository.class);
    private final QuizAttemptRepository attemptRepo = mock(QuizAttemptRepository.class);
    private final CourseProgressService progressSvc = mock(CourseProgressService.class);
    private final UserRepository userRepo = mock(UserRepository.class);

    private InstructorAnalyticsSummaryService service() {
        return new InstructorAnalyticsSummaryService(
                missedSvc, aiProvider, courseRepo, ciRepo, enrollmentRepo, attemptRepo, progressSvc, userRepo);
    }

    @Test
    void resolveUserAndAccessValidationBranches() {
        InstructorAnalyticsSummaryService svc = service();

        assertThrows(InvalidCredentialsException.class, () -> svc.resolveUser(null));
        assertThrows(InvalidCredentialsException.class, () -> svc.resolveUser(new TestingAuthenticationToken(null, null)));

        User u = new User();
        u.setId(1);
        u.setRole("instructor");
        u.setAccountStatus("active");
        assertSame(u, svc.resolveUser(new TestingAuthenticationToken(u, null)));

        when(userRepo.findByEmail("x@test.com")).thenReturn(Optional.of(u));
        assertSame(u, svc.resolveUser(new TestingAuthenticationToken("x@test.com", null)));
        when(userRepo.findByEmail("missing")).thenReturn(Optional.empty());
        assertThrows(InvalidCredentialsException.class, () -> svc.resolveUser(new TestingAuthenticationToken("missing", null)));

        assertThrows(InvalidCredentialsException.class, () -> svc.getPerformanceTrendSummary(null, 1, true, null, false));
        assertThrows(IllegalArgumentException.class, () -> svc.getPerformanceTrendSummary(u, null, true, null, false));

        User student = new User();
        student.setId(2);
        student.setRole("student");
        assertThrows(AccessDeniedException.class, () -> svc.getPerformanceTrendSummary(student, 1, true, null, false));

        User suspended = new User();
        suspended.setId(3);
        suspended.setRole("instructor");
        suspended.setAccountStatus("suspended");
        assertThrows(AccessDeniedException.class, () -> svc.getPerformanceTrendSummary(suspended, 1, true, null, false));

        when(courseRepo.findById(99)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> svc.getPerformanceTrendSummary(u, 99, true, null, false));

        Course deleted = new Course();
        deleted.setId(98);
        deleted.setDeleted(true);
        when(courseRepo.findById(98)).thenReturn(Optional.of(deleted));
        assertThrows(ResourceNotFoundException.class, () -> svc.getPerformanceTrendSummary(u, 98, true, null, false));

        Course c = new Course();
        c.setId(10);
        c.setInstructor(student);
        when(courseRepo.findById(10)).thenReturn(Optional.of(c));
        when(ciRepo.existsByCourseIdAndInstructorId(10, 1)).thenReturn(false);
        assertThrows(AccessDeniedException.class, () -> svc.getPerformanceTrendSummary(u, 10, true, null, false));
    }

    @Test
    void generateMetricsAndReviewAllDecisionsAndBranches() {
        InstructorAnalyticsSummaryService svc = service();
        User admin = new User();
        admin.setId(1);
        admin.setRole("admin");
        Course c = new Course();
        c.setId(10);
        c.setTitle("Algo");
        when(courseRepo.findById(10)).thenReturn(Optional.of(c));

        when(missedSvc.getMissedTopicsAiFeed(admin, 10, 5, " ", null, null, null, false))
                .thenReturn(new MissedTopicsAiFeedDto());
        when(enrollmentRepo.findByCourseId(10)).thenReturn(null);

        Quiz qPassing = new Quiz();
        qPassing.setPassingMarks(BigDecimal.valueOf(5));
        QuizAttempt a1 = new QuizAttempt();
        a1.setObtainedMarks(null);
        QuizAttempt a2 = new QuizAttempt();
        a2.setObtainedMarks(BigDecimal.valueOf(6));
        a2.setQuiz(qPassing);
        QuizAttempt a3 = new QuizAttempt();
        a3.setObtainedMarks(BigDecimal.valueOf(6));
        Quiz qTotal = new Quiz();
        qTotal.setTotalMarks(BigDecimal.TEN);
        a3.setQuiz(qTotal);
        QuizAttempt a4 = new QuizAttempt();
        a4.setObtainedMarks(BigDecimal.ONE);
        when(attemptRepo.findAttemptsForPerformanceExport(10, null, false, null, null))
                .thenReturn(List.of(a1, a2, a3, a4));

        when(aiProvider.summarizePerformanceTrends(any())).thenReturn(new PerformanceSummaryResult(
                List.of("S1"), List.of("W1"), "At risk", List.of("A1"), "AI-generated", "FLASK_AI", false, null));

        AiPerformanceSummaryResponse res = svc.getPerformanceTrendSummary(admin, 10, true, " ", false);
        assertNotNull(res.getSummaryId());

        // Review validation
        assertThrows(IllegalArgumentException.class, () -> svc.reviewPerformanceSummary(admin, null, new AiPerformanceSummaryReviewRequest()));
        assertThrows(IllegalArgumentException.class, () -> svc.reviewPerformanceSummary(admin, " ", new AiPerformanceSummaryReviewRequest()));
        assertThrows(IllegalArgumentException.class, () -> svc.reviewPerformanceSummary(admin, res.getSummaryId(), null));
        assertThrows(IllegalArgumentException.class, () -> svc.reviewPerformanceSummary(admin, res.getSummaryId(), new AiPerformanceSummaryReviewRequest()));
        AiPerformanceSummaryReviewRequest missingIdReq = new AiPerformanceSummaryReviewRequest();
        missingIdReq.setDecision("EDIT");
        assertThrows(ResourceNotFoundException.class, () -> svc.reviewPerformanceSummary(admin, "missing", missingIdReq));

        // EDIT with all optional fields
        AiPerformanceSummaryReviewRequest editReq = new AiPerformanceSummaryReviewRequest();
        editReq.setDecision("EDIT");
        editReq.setStrengths(List.of("S2"));
        editReq.setWeakTopics(List.of("W2"));
        editReq.setAtRiskSummary("Edited risk");
        editReq.setRecommendedActions(List.of("Act2"));
        editReq.setInstructorNotes("Notes");
        assertEquals("DRAFT", svc.reviewPerformanceSummary(admin, res.getSummaryId(), editReq).getReviewStatus());

        // Invalid decision
        AiPerformanceSummaryReviewRequest badDec = new AiPerformanceSummaryReviewRequest();
        badDec.setDecision("UNKNOWN");
        assertThrows(IllegalArgumentException.class, () -> svc.reviewPerformanceSummary(admin, res.getSummaryId(), badDec));

        // ACCEPT
        AiPerformanceSummaryReviewRequest accReq = new AiPerformanceSummaryReviewRequest();
        accReq.setDecision("ACCEPT");
        assertEquals("ACCEPTED", svc.reviewPerformanceSummary(admin, res.getSummaryId(), accReq).getReviewStatus());

        // DISCARD then try EDIT / ACCEPT
        AiPerformanceSummaryReviewRequest discReq = new AiPerformanceSummaryReviewRequest();
        discReq.setDecision("DISCARD");
        assertEquals("DISCARDED", svc.reviewPerformanceSummary(admin, res.getSummaryId(), discReq).getReviewStatus());
        assertThrows(IllegalStateException.class, () -> svc.reviewPerformanceSummary(admin, res.getSummaryId(), editReq));
        assertThrows(IllegalStateException.class, () -> svc.reviewPerformanceSummary(admin, res.getSummaryId(), accReq));
    }

    @Test
    void cacheHitAndBuildAnonymizedMetricsFullCoverage() {
        InstructorAnalyticsSummaryService svc = service();
        User admin = new User();
        admin.setId(1);
        admin.setRole("admin");
        Course c = new Course();
        c.setId(10);
        c.setTitle("Algo");
        when(courseRepo.findById(10)).thenReturn(Optional.of(c));

        // Enrollments: null, null student, completed=100, low=20, exception
        User s1 = new User();
        s1.setId(101);
        User s2 = new User();
        s2.setId(102);
        User s3 = new User();
        s3.setId(103);
        Enrollment eNullStu = new Enrollment();
        Enrollment e1 = new Enrollment();
        e1.setStudent(s1);
        Enrollment e2 = new Enrollment();
        e2.setStudent(s2);
        Enrollment e3 = new Enrollment();
        e3.setStudent(s3);
        when(enrollmentRepo.findByCourseId(10)).thenReturn(java.util.Arrays.asList(null, eNullStu, e1, e2, e3));

        CourseProgressResponse p100 = new CourseProgressResponse();
        p100.setPercentage(100.0);
        CourseProgressResponse p20 = new CourseProgressResponse();
        p20.setPercentage(20.0);
        when(progressSvc.getCourseProgress(101, 10)).thenReturn(p100);
        when(progressSvc.getCourseProgress(102, 10)).thenReturn(p20);
        when(progressSvc.getCourseProgress(103, 10)).thenThrow(new RuntimeException("boom"));

        // QuizAttempts: null, failed totalMarks, failed with student
        Quiz qTotal = new Quiz();
        qTotal.setTotalMarks(BigDecimal.valueOf(100));
        QuizAttempt failAttempt = new QuizAttempt();
        failAttempt.setObtainedMarks(BigDecimal.TEN);
        failAttempt.setQuiz(qTotal);
        failAttempt.setStudent(s2);
        when(attemptRepo.findAttemptsForPerformanceExport(10, null, false, null, null))
                .thenReturn(java.util.Arrays.asList(null, failAttempt));

        // Non-null aiFeed with weakestTopics & hardestQuestions (including null entries)
        MissedTopicMetricDto topicDto = new MissedTopicMetricDto();
        topicDto.setTopic("Graphs");
        MissedQuestionMetricDto qDto = new MissedQuestionMetricDto();
        qDto.setTopic("Graphs");
        qDto.setQuestionType("MULTIPLE_CHOICE");
        MissedTopicsAiFeedDto feed = new MissedTopicsAiFeedDto();
        feed.setWeakestTopics(java.util.Arrays.asList(null, topicDto));
        feed.setHardestQuestions(java.util.Arrays.asList(null, qDto));
        when(missedSvc.getMissedTopicsAiFeed(admin, 10, 5, null, null, null, null, false))
                .thenReturn(feed);
        when(aiProvider.summarizePerformanceTrends(any())).thenReturn(new PerformanceSummaryResult(
                List.of("S1"), List.of("W1"), "At risk", List.of("A1"), "AI-generated", "FLASK_AI", false, null));

        // 1st call populates cache
        AiPerformanceSummaryResponse first = svc.getPerformanceTrendSummary(admin, 10, false, null, false);
        assertFalse(first.isCached());
        // 2nd call hits cache
        AiPerformanceSummaryResponse cached = svc.getPerformanceTrendSummary(admin, 10, false, null, false);
        assertTrue(cached.isCached());

        // Null aiFeed + null submittedAttempts
        when(missedSvc.getMissedTopicsAiFeed(admin, 10, 5, "EXAM", null, null, null, true)).thenReturn(null);
        when(attemptRepo.findAttemptsForPerformanceExport(10, null, true, null, null)).thenReturn(null);
        assertNotNull(svc.getPerformanceTrendSummary(admin, 10, true, "EXAM", true));
    }
}
