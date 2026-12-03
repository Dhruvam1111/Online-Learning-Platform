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

class StudentNotificationControllerCoverageTest {
    private final StudentNotificationService service = mock(StudentNotificationService.class);
    private final StudentNotificationController controller = new StudentNotificationController(service);
    private final User user = mock(User.class);
    private final Authentication auth = new UsernamePasswordAuthenticationToken(user, null);

    @Test
    void notificationsReturnsUnreadItems() {
        List<StudentNotificationResponse> items = List.of(mock(StudentNotificationResponse.class));
        when(service.getStudentNotifications(user, true)).thenReturn(items);
        var response = controller.getNotifications(true, auth);
        assertEquals(200, response.getStatusCode().value());
        assertSame(items, response.getBody());
    }

    @Test
    void unreadCountReturnsMap() {
        when(service.getUnreadCount(user)).thenReturn(8L);
        var response = controller.getUnreadCount(auth);
        assertEquals(200, response.getStatusCode().value());
        assertEquals(Map.of("unreadCount", 8L), response.getBody());
    }

    @Test
    void markAsReadReturnsUpdatedItem() {
        var item = mock(StudentNotificationResponse.class);
        when(service.markAsRead(user, 4)).thenReturn(item);
        var response = controller.markAsRead(4, auth);
        assertEquals(200, response.getStatusCode().value());
        assertSame(item, response.getBody());
    }

    @Test
    void markAllAsReadReturnsCountInMessage() {
        when(service.markAllAsRead(user)).thenReturn(4);
        var response = controller.markAllAsRead(auth);
        assertEquals(200, response.getStatusCode().value());
        assertTrue(response.getBody().isSuccess());
        assertEquals("Marked 4 notifications as read", response.getBody().getMessage());
    }

    @Test
    void missingAuthenticationIsRejected() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> controller.getUnreadCount(null));
        assertEquals(401, ex.getStatusCode().value());
        verifyNoInteractions(service);
    }

    @Test
    void nonUserPrincipalIsRejected() {
        Authentication wrong = new UsernamePasswordAuthenticationToken("anonymousUser", null);
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> controller.getUnreadCount(wrong));
        assertEquals(401, ex.getStatusCode().value());
        verifyNoInteractions(service);
    }
}
