package com.olp.controller;

import com.olp.dto.*;
import com.olp.entity.User;
import com.olp.service.InstructorGamificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class InstructorGamificationControllerCoverageTest {
    private final InstructorGamificationService service = mock(InstructorGamificationService.class);
    private final InstructorGamificationController controller = new InstructorGamificationController(service);
    private final User user = mock(User.class);
    private final Authentication auth = mock(Authentication.class);
    @BeforeEach void setUp() { when(service.resolveUser(auth)).thenReturn(user); }
    @Test void limits() {
        GamificationAdminLimitsDto expected = mock(GamificationAdminLimitsDto.class);
        when(service.getAdminLimits()).thenReturn(expected);
        var response = controller.getAdminLimits();
        assertEquals(200, response.getStatusCode().value());
        assertSame(expected, response.getBody());
        verify(service).getAdminLimits();
    }
    @Test void updateLimits() {
        GamificationAdminLimitsDto request = mock(GamificationAdminLimitsDto.class);
        GamificationAdminLimitsDto expected = mock(GamificationAdminLimitsDto.class);
        when(service.updateAdminLimits(user, request)).thenReturn(expected);
        var response = controller.updateAdminLimits(request, auth);
        assertEquals(200, response.getStatusCode().value());
        assertSame(expected, response.getBody());
        verify(service).updateAdminLimits(user, request);
    }
    @Test void upsertRules() {
        CourseGamificationRulesRequest request = mock(CourseGamificationRulesRequest.class);
        CourseGamificationRulesResponse expected = mock(CourseGamificationRulesResponse.class);
        when(service.upsertCourseRules(user, 7, request)).thenReturn(expected);
        var response = controller.upsertCourseRules(7, request, auth);
        assertEquals(200, response.getStatusCode().value());
        assertSame(expected, response.getBody());
        verify(service).upsertCourseRules(user, 7, request);
    }
    @Test void createChallenge() {
        CourseChallengeRequest request = mock(CourseChallengeRequest.class);
        CourseChallengeAdminResponse expected = mock(CourseChallengeAdminResponse.class);
        when(service.createCourseChallenge(user, 7, request)).thenReturn(expected);
        var response = controller.createCourseChallenge(7, request, auth);
        assertEquals(201, response.getStatusCode().value());
        assertSame(expected, response.getBody());
        verify(service).createCourseChallenge(user, 7, request);
    }
    @Test void updateChallenge() {
        CourseChallengeRequest request = mock(CourseChallengeRequest.class);
        CourseChallengeAdminResponse expected = mock(CourseChallengeAdminResponse.class);
        when(service.updateCourseChallenge(user, 7, 8, request)).thenReturn(expected);
        var response = controller.updateCourseChallenge(7, 8, request, auth);
        assertEquals(200, response.getStatusCode().value());
        assertSame(expected, response.getBody());
        verify(service).updateCourseChallenge(user, 7, 8, request);
    }
    @Test void rules() {
        CourseGamificationRulesResponse expected = mock(CourseGamificationRulesResponse.class);
        when(service.getCourseRules(user, 7)).thenReturn(expected);
        var response = controller.getCourseRules(7, auth);
        assertEquals(200, response.getStatusCode().value());
        assertSame(expected, response.getBody());
        verify(service).getCourseRules(user, 7);
    }
    @Test void toggles() {
        Map<String,Object> expected = Map.of("enabled", true);
        when(service.getCourseToggles(user, 7)).thenReturn(expected);
        var response = controller.getCourseToggles(7, auth);
        assertEquals(200, response.getStatusCode().value());
        assertEquals(expected, response.getBody());
        verify(service).getCourseToggles(user, 7);
    }
    @Test void updateToggles() {
        var request = mock(CourseGamificationTogglesRequest.class);
        Map<String,Object> expected = Map.of("enabled", false);
        when(service.updateCourseToggles(user, 7, request)).thenReturn(expected);
        var response = controller.updateCourseToggles(7, request, auth);
        assertEquals(200, response.getStatusCode().value());
        assertEquals(expected, response.getBody());
        verify(service).updateCourseToggles(user, 7, request);
    }
    @Test void challenges() {
        List<CourseChallengeAdminResponse> expected = List.of(mock(CourseChallengeAdminResponse.class));
        when(service.listCourseChallenges(user, 7)).thenReturn(expected);
        var response = controller.listCourseChallenges(7, auth);
        assertEquals(200, response.getStatusCode().value());
        assertEquals(expected, response.getBody());
        verify(service).listCourseChallenges(user, 7);
    }
    @Test void toggleChallenge() {
        CourseChallengeAdminResponse expected = mock(CourseChallengeAdminResponse.class);
        when(service.toggleCourseChallenge(user, 7, 8)).thenReturn(expected);
        var response = controller.toggleCourseChallenge(7, 8, auth);
        assertEquals(200, response.getStatusCode().value());
        assertSame(expected, response.getBody());
        verify(service).toggleCourseChallenge(user, 7, 8);
    }
    @Test void deleteChallenge() {
        var response = controller.deleteCourseChallenge(7, 8, auth);
        assertEquals(200, response.getStatusCode().value());
        assertEquals(Map.of("deleted", true, "challengeId", 8), response.getBody());
        verify(service).deleteCourseChallenge(user, 7, 8);
    }

}
