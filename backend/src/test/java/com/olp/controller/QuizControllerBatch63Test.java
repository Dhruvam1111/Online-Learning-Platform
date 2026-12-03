package com.olp.controller;

import com.olp.dto.*;
import com.olp.entity.User;
import com.olp.service.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class QuizControllerBatch63Test {
    @Test
    void reviewToggleDelegatesSettingsUpdate() {
        QuizService service = mock(QuizService.class);
        QuizController controller = new QuizController(service);
        User user = mock(User.class);
        Authentication auth = new UsernamePasswordAuthenticationToken(user, null);
        QuizSettingsRequest request = mock(QuizSettingsRequest.class);
        QuizSettingsResponse expected = mock(QuizSettingsResponse.class);
        when(service.resolveUser(auth)).thenReturn(user);
        when(service.configureQuizSettings(user, 12, request)).thenReturn(expected);
        var response = controller.updateReviewToggle(12, request, auth);
        assertEquals(200, response.getStatusCode().value());
        assertSame(expected, response.getBody());
        verify(service).configureQuizSettings(user, 12, request);
    }
}
