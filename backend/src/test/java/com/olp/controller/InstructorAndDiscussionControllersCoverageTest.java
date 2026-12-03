package com.olp.controller;

import com.olp.dto.*;
import com.olp.entity.User;
import com.olp.service.CourseDiscussionService;
import com.olp.service.InstructorEnrollmentAnalyticsService;
import com.olp.service.InstructorPerformanceService;
import com.olp.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InstructorAndDiscussionControllersCoverageTest {

    private final Authentication auth = mock(Authentication.class);
    private final User user = new User();

    @Test
    void courseDiscussionControllerCoversAllEndpointsAndBranches() {
        CourseDiscussionService svc = mock(CourseDiscussionService.class);
        NotificationService notif = mock(NotificationService.class);
        when(notif.resolveUser(auth)).thenReturn(user);
        CourseDiscussionController ctrl = new CourseDiscussionController(svc, notif);

        when(svc.getCourseDiscussionsForInstructor(1, false, 2, user)).thenReturn(List.of());
        when(svc.addReply(eq(3), any(), eq(user))).thenReturn(null);
        when(svc.toggleAnswered(3, true, user)).thenReturn(null);
        when(svc.toggleAnswered(3, null, user)).thenReturn(null);
        when(svc.togglePinned(3, true, user)).thenReturn(null);
        when(svc.togglePinned(3, null, user)).thenReturn(null);
        when(svc.toggleOfficialAnswer(4, true, user)).thenReturn(null);
        when(svc.toggleOfficialAnswer(4, null, user)).thenReturn(null);
        when(svc.moderateDiscussion(eq(3), any(), eq(user))).thenReturn(null);
        when(svc.moderateReply(eq(4), any(), eq(user))).thenReturn(null);
        when(svc.getCourseModerationLogs(1, user)).thenReturn(List.of());
        when(svc.getAdminEscalatedLogs(user)).thenReturn(List.of());
        when(svc.getCourseDiscussionsForViewer(1, false, user)).thenReturn(List.of());
        when(svc.createQuestion(eq(1), any(), eq(user))).thenReturn(null);
        when(svc.getDiscussionThread(3, user)).thenReturn(null);

        assertEquals(HttpStatus.OK, ctrl.getInstructorCourseDiscussions(1, false, 2, auth).getStatusCode());
        assertEquals(HttpStatus.CREATED, ctrl.postInstructorReply(3, new DiscussionReplyRequest(), auth).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.toggleDiscussionAnswered(3, Map.of("answered", true), auth).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.toggleDiscussionAnswered(3, null, auth).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.toggleDiscussionPinned(3, Map.of("pinned", true), auth).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.toggleDiscussionPinned(3, null, auth).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.toggleOfficialAnswer(4, Map.of("officialAnswer", true), auth).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.toggleOfficialAnswer(4, null, auth).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.moderateDiscussion(3, new DiscussionModerationRequest(), auth).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.moderateReply(4, new DiscussionModerationRequest(), auth).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.getCourseModerationLogs(1, auth).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.getAdminEscalatedLogs(auth).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.getCourseDiscussions(1, false, auth).getStatusCode());
        assertEquals(HttpStatus.CREATED, ctrl.createCourseDiscussion(1, new DiscussionQuestionRequest(), auth).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.getDiscussionThread(3, auth).getStatusCode());
        assertEquals(HttpStatus.CREATED, ctrl.createDiscussionReply(3, new DiscussionReplyRequest(), auth).getStatusCode());
    }

    @Test
    void instructorAnalyticsControllerCoversAllEndpoints() {
        InstructorEnrollmentAnalyticsService svc = mock(InstructorEnrollmentAnalyticsService.class);
        when(svc.resolveUser(auth)).thenReturn(user);
        InstructorAnalyticsController ctrl = new InstructorAnalyticsController(svc);
        LocalDateTime now = LocalDateTime.now();

        when(svc.getCourseEnrollmentAnalytics(1, "daily", 30, now, now, 30, user)).thenReturn(null);
        when(svc.getActiveVsDroppedStats(1, 30, user)).thenReturn(null);
        when(svc.getInstructorOverview("daily", 30, now, now, user)).thenReturn(null);

        assertEquals(HttpStatus.OK, ctrl.getCourseEnrollmentAnalytics(1, "daily", 30, now, now, 30, auth).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.getActiveVsDroppedStats(1, 30, auth).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.getInstructorOverview("daily", 30, now, now, auth).getStatusCode());
    }

    @Test
    void instructorPerformanceControllerCoversAllEndpoints() {
        InstructorPerformanceService svc = mock(InstructorPerformanceService.class);
        when(svc.resolveUser(auth)).thenReturn(user);
        InstructorPerformanceController ctrl = new InstructorPerformanceController(svc);

        when(svc.getCourseAssessmentsOverview(1, user)).thenReturn(null);
        when(svc.getAssessmentSummary(1, "QUIZ", 2, user)).thenReturn(null);
        when(svc.getStudentsPerformanceForAssessment(1, "QUIZ", 2, "", 0, 10, user)).thenReturn(null);
        when(svc.getStudentAttemptsForAssessment(1, "QUIZ", 2, 3, user)).thenReturn(null);
        when(svc.getStudentCoursePerformanceReport(1, 3, user)).thenReturn(null);

        assertEquals(HttpStatus.OK, ctrl.getCourseAssessmentsOverview(1, auth).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.getAssessmentSummary(1, "QUIZ", 2, auth).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.getStudentsPerformanceForAssessment(1, "QUIZ", 2, "", 0, 10, auth).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.getStudentAttemptsForAssessment(1, "QUIZ", 2, 3, auth).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.getStudentCoursePerformanceReport(1, 3, auth).getStatusCode());
    }
}
