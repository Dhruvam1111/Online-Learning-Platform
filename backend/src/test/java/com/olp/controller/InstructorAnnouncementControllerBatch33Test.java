package com.olp.controller;
import com.olp.dto.*;
import com.olp.dto.PaymentSimulationDtos.*;
import com.olp.entity.User;
import com.olp.service.*;
import java.util.*;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.data.domain.*;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InstructorAnnouncementControllerBatch33Test {
    final InstructorAnnouncementService service = mock(InstructorAnnouncementService.class);
    final NotificationService notifications = mock(NotificationService.class);
    final User user = mock(User.class);
    final Authentication auth = mock(Authentication.class);
    final InstructorAnnouncementController controller = new InstructorAnnouncementController(service,notifications);
    void authenticated() {when(notifications.resolveUser(auth)).thenReturn(user); when(user.getId()).thenReturn(7);}

    @Test void update() {
        authenticated();
        var request = mock(AnnouncementRequest.class);
        var expected = mock(AnnouncementResponse.class);
        when(service.updateAnnouncement(7,4,2,request)).thenReturn(expected);
        assertSame(expected,controller.updateAnnouncement(4,2,request,auth).getBody());
    }
    @Test void delete() {
        authenticated();
        assertEquals(Map.of("message","Announcement deleted successfully"),controller.deleteAnnouncement(4,2,auth).getBody());
        verify(service).deleteAnnouncement(7,4,2);
    }
    @Test void publicAnnouncements() {
        var expected = List.of(mock(AnnouncementResponse.class));
        when(service.getCourseAnnouncementsPublic(4)).thenReturn(expected);
        assertSame(expected,controller.getPublicCourseAnnouncements(4).getBody());
    }

}
