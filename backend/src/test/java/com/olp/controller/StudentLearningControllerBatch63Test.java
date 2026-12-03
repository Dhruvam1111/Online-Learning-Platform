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

class StudentLearningControllerBatch63Test {
    private final StudentLearningService service = mock(StudentLearningService.class);
    private final StudentLearningController controller = new StudentLearningController(service);

    private void assertUnauthorized(Authentication auth) {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.getPlaybackPosition(12, auth));
        assertEquals(401, error.getStatusCode().value());
        assertEquals("User is not authenticated", error.getReason());
        verifyNoInteractions(service);
    }

    @Test
    void missingAuthenticationIsRejected() {
        assertUnauthorized(null);
    }

    @Test
    void nonUserPrincipalIsRejected() {
        assertUnauthorized(new UsernamePasswordAuthenticationToken("student@example.com", null));
    }
}
