package com.olp.controller;

import com.olp.dto.*;
import com.olp.entity.User;
import com.olp.service.StudentGamificationService;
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

class StudentGamificationControllerCoverageTest {
    private final StudentGamificationService service = mock(StudentGamificationService.class);
    private final StudentGamificationController controller = new StudentGamificationController(service);
    private final User user = mock(User.class);
    private final Authentication auth = mock(Authentication.class);
    @BeforeEach void setUp() { when(auth.getPrincipal()).thenReturn(user); }
    @Test void profile() {
        GamificationProfileResponse expected = mock(GamificationProfileResponse.class);
        when(service.getProfile(user)).thenReturn(expected);
        var response = controller.getProfile(auth);
        assertEquals(200, response.getStatusCode().value());
        assertSame(expected, response.getBody());
        verify(service).getProfile(user);
    }
    @Test void badges() {
        List<BadgeResponse> expected = List.of(mock(BadgeResponse.class));
        when(service.getAllBadgesForStudent(user)).thenReturn(expected);
        var response = controller.getBadges(auth);
        assertEquals(200, response.getStatusCode().value());
        assertEquals(expected, response.getBody());
        verify(service).getAllBadgesForStudent(user);
    }
    @Test void leaderboard() {
        List<LeaderboardEntryDto> expected = List.of(mock(LeaderboardEntryDto.class));
        when(service.getLeaderboard(user, 7, 20)).thenReturn(expected);
        var response = controller.getLeaderboard(7, 20, auth);
        assertEquals(200, response.getStatusCode().value());
        assertEquals(expected, response.getBody());
        verify(service).getLeaderboard(user, 7, 20);
    }
    @Test void courseLeaderboard() {
        Map<String,Object> expected = Map.of("enabled", true);
        when(service.getCourseLeaderboardWithMeta(user, 7, 20)).thenReturn(expected);
        var response = controller.getCourseLeaderboard(7, 20, auth);
        assertEquals(200, response.getStatusCode().value());
        assertEquals(expected, response.getBody());
        verify(service).getCourseLeaderboardWithMeta(user, 7, 20);
    }
    @Test void settings() {
        Map<String,Object> expected = Map.of("enabled", true);
        when(service.getCourseGamificationSettingsForStudent(user, 7)).thenReturn(expected);
        var response = controller.getCourseGamificationSettings(7, auth);
        assertEquals(200, response.getStatusCode().value());
        assertEquals(expected, response.getBody());
        verify(service).getCourseGamificationSettingsForStudent(user, 7);
    }
    @Test void alias() {
        LeaderboardAliasResponse expected = mock(LeaderboardAliasResponse.class);
        when(service.getLeaderboardAliasPreference(user, 7)).thenReturn(expected);
        var response = controller.getLeaderboardAlias(7, auth);
        assertEquals(200, response.getStatusCode().value());
        assertSame(expected, response.getBody());
        verify(service).getLeaderboardAliasPreference(user, 7);
    }
    @Test void updateAlias() {
        var request = mock(LeaderboardAliasRequest.class);
        LeaderboardAliasResponse expected = mock(LeaderboardAliasResponse.class);
        when(service.updateLeaderboardAliasPreference(user, request)).thenReturn(expected);
        var response = controller.updateLeaderboardAlias(request, auth);
        assertEquals(200, response.getStatusCode().value());
        assertSame(expected, response.getBody());
        verify(service).updateLeaderboardAliasPreference(user, request);
    }
    @Test void challenges() {
        List<LearningChallengeResponse> expected = List.of(mock(LearningChallengeResponse.class));
        when(service.getActiveChallenges(user, 7)).thenReturn(expected);
        var response = controller.getChallenges(7, auth);
        assertEquals(200, response.getStatusCode().value());
        assertEquals(expected, response.getBody());
        verify(service).getActiveChallenges(user, 7);
    }
    @Test void recordActivity() {
        var request = mock(RecordActivityRequest.class);
        var expected = mock(GamificationProfileResponse.class);
        when(service.recordActivity(user, request.getActivityType(), request.getReferenceId(), request.getDescription(), request.getCourseId())).thenReturn(expected);
        var response = controller.recordActivity(request, auth);
        assertEquals(200, response.getStatusCode().value());
        assertSame(expected, response.getBody());
        verify(service).recordActivity(user, request.getActivityType(), request.getReferenceId(), request.getDescription(), request.getCourseId());
    }
    @Test void nullAuthentication() {
        var ex = assertThrows(ResponseStatusException.class, () -> controller.getProfile(null));
        assertEquals(401, ex.getStatusCode().value());
        verifyNoInteractions(service);
    }
    @Test void wrongPrincipal() {
        when(auth.getPrincipal()).thenReturn("anonymous");
        var ex = assertThrows(ResponseStatusException.class, () -> controller.getProfile(auth));
        assertEquals(401, ex.getStatusCode().value());
        verifyNoInteractions(service);
    }

}
