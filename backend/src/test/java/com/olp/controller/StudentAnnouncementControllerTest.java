package com.olp.controller;

import com.olp.dto.*;
import com.olp.entity.User;
import com.olp.service.CourseAnnouncementService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.ResponseEntity;
import java.util.List;
import java.util.Map;
import java.time.OffsetDateTime;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StudentAnnouncementControllerTest {
    private final CourseAnnouncementService service = mock(CourseAnnouncementService.class);
    private final StudentAnnouncementController controller = new StudentAnnouncementController(service);
    private final Authentication auth = mock(Authentication.class);
    private final User user = mock(User.class);
    @BeforeEach
    void setUp() {
        when(auth.getPrincipal()).thenReturn(user);
    }
    @Test
    void listsAnnouncements() {
        List<CourseAnnouncementResponse> expected = List.of(mock(CourseAnnouncementResponse.class));
        when(service.getCourseAnnouncements(user, 7)).thenReturn(expected);
        ResponseEntity<List<CourseAnnouncementResponse>> result = controller.getCourseAnnouncements(7, auth);
        assertEquals(200, result.getStatusCode().value());
        assertSame(expected, result.getBody());
        verify(service).getCourseAnnouncements(user, 7);
    }
    @Test
    void getsAnnouncement() {
        CourseAnnouncementResponse expected = mock(CourseAnnouncementResponse.class);
        when(service.getAnnouncementById(user, 8)).thenReturn(expected);
        ResponseEntity<CourseAnnouncementResponse> result = controller.getAnnouncement(8, auth);
        assertEquals(200, result.getStatusCode().value());
        assertSame(expected, result.getBody());
        verify(service).getAnnouncementById(user, 8);
    }
    @Test
    void createsAnnouncement() {
        CourseAnnouncementRequest request = mock(CourseAnnouncementRequest.class);
        CourseAnnouncementResponse expected = mock(CourseAnnouncementResponse.class);
        when(service.createAnnouncement(user, 7, request)).thenReturn(expected);
        ResponseEntity<CourseAnnouncementResponse> result = controller.createAnnouncement(7, request, auth);
        assertEquals(201, result.getStatusCode().value());
        assertSame(expected, result.getBody());
        verify(service).createAnnouncement(user, 7, request);
    }
    @Test
    void rejectsMissingAuthentication() {
        
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> controller.getCourseAnnouncements(7, null));
        assertEquals(401, ex.getStatusCode().value());
        verifyNoInteractions(service);
    }
    @Test
    void rejectsNonUserPrincipal() {
        when(auth.getPrincipal()).thenReturn("anonymous");
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> controller.getAnnouncement(8, auth));
        assertEquals(401, ex.getStatusCode().value());
        verifyNoInteractions(service);
    }
    @Test
    void rejectsNullPrincipal() {
        when(auth.getPrincipal()).thenReturn(null);
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> controller.getCourseAnnouncements(7, auth));
        assertEquals(401, ex.getStatusCode().value());
        verifyNoInteractions(service);
    }

}
