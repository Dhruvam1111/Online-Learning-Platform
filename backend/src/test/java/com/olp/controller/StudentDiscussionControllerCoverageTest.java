package com.olp.controller;

import com.olp.dto.*;
import com.olp.entity.User;
import com.olp.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.ResponseEntity;
import java.util.*;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StudentDiscussionControllerCoverageTest {
    private final CourseDiscussionService service = mock(CourseDiscussionService.class);
    private final StudentDiscussionController controller = new StudentDiscussionController(service);
    private final User user = mock(User.class);
    private final Authentication auth = new UsernamePasswordAuthenticationToken(user, null);

    @Test
    void getDiscussionsReturnsList() {
        List<CourseDiscussionResponse> items = List.of(mock(CourseDiscussionResponse.class));
        when(service.getDiscussions(user, 1, "general")).thenReturn(items);
        var response = controller.getDiscussions(1, "general", auth);
        assertEquals(200, response.getStatusCode().value());
        assertSame(items, response.getBody());
    }

    @Test
    void createDiscussionReturnsCreated() {
        var request = mock(CourseDiscussionRequest.class);
        var item = mock(CourseDiscussionResponse.class);
        when(service.createDiscussion(user, 1, request)).thenReturn(item);
        var response = controller.createDiscussion(1, request, auth);
        assertEquals(201, response.getStatusCode().value());
        assertSame(item, response.getBody());
    }

    @Test
    void detailsReturnsServiceMap() {
        Map<String, Object> details = Map.of("id", 3);
        when(service.getDiscussionDetails(user, 3)).thenReturn(details);
        var response = controller.getDiscussionDetails(3, auth);
        assertEquals(200, response.getStatusCode().value());
        assertSame(details, response.getBody());
    }

    @Test
    void replyReturnsCreated() {
        var request = mock(DiscussionReplyRequest.class);
        var item = mock(DiscussionReplyResponse.class);
        when(service.replyToDiscussion(user, 3, request)).thenReturn(item);
        var response = controller.replyToDiscussion(3, request, auth);
        assertEquals(201, response.getStatusCode().value());
        assertSame(item, response.getBody());
    }

    @Test
    void upvoteReturnsUpdatedDiscussion() {
        var item = mock(CourseDiscussionResponse.class);
        when(service.upvoteDiscussion(user, 3)).thenReturn(item);
        var response = controller.upvoteDiscussion(3, auth);
        assertEquals(200, response.getStatusCode().value());
        assertSame(item, response.getBody());
    }

    @Test
    void missingAuthenticationIsRejected() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> controller.getDiscussions(1, null, null));
        assertEquals(401, ex.getStatusCode().value());
        verifyNoInteractions(service);
    }

    @Test
    void nonUserPrincipalIsRejected() {
        Authentication wrong = new UsernamePasswordAuthenticationToken("anonymousUser", null);
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> controller.getDiscussions(1, null, wrong));
        assertEquals(401, ex.getStatusCode().value());
        verifyNoInteractions(service);
    }
}
