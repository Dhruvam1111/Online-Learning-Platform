package com.olp.service;

import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.security.core.Authentication;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NotificationServiceBatch39Test {
    private final NotificationRepository repo = mock(NotificationRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final EmailService email = mock(EmailService.class);
    private final NotificationService service = new NotificationService(repo, users, email);
    private User user() {
        User u = new User("Learner", "learner@example.test", "hash", "student", "active");
        u.setId(1); return u;
    }
    private void saveEcho() { when(repo.save(any(Notification.class))).thenAnswer(i -> i.getArgument(0)); }

    @Test void resolvesPrincipalOrEmail() {
        Authentication auth = mock(Authentication.class);
        assertThrows(InvalidCredentialsException.class, () -> service.resolveUser(null));
        assertThrows(InvalidCredentialsException.class, () -> service.resolveUser(auth));
        User u = user();
        when(auth.getPrincipal()).thenReturn(u);
        assertSame(u, service.resolveUser(auth));
        when(auth.getPrincipal()).thenReturn("learner");
        when(auth.getName()).thenReturn(u.getEmail());
        when(users.findByEmail(u.getEmail())).thenReturn(Optional.of(u), Optional.empty());
        assertSame(u, service.resolveUser(auth));
        assertThrows(InvalidCredentialsException.class, () -> service.resolveUser(auth));
    }
    @Test void rejectsInvalidPayloadsAndRecipients() {
        User u = user();
        NotificationPayload valid = NotificationPayload.of("message");
        assertThrows(IllegalArgumentException.class, () -> service.notify(null,"x",valid));
        assertThrows(IllegalArgumentException.class, () -> service.notify(new User(),"x",valid));
        assertThrows(IllegalArgumentException.class, () -> service.notify(u,"x",(NotificationPayload)null));
        assertThrows(IllegalArgumentException.class, () -> service.notify(u,"x",new NotificationPayload()));
        assertThrows(IllegalArgumentException.class, () -> service.notify(u,"x",NotificationPayload.of("  ")));
        assertThrows(IllegalArgumentException.class, () -> service.notify(u,"x",(Map<String,Object>)null));
        verifyNoInteractions(repo,email);
    }
    @ParameterizedTest @CsvSource({"ANNOUNCEMENT,New Course Announcement","DISCUSSION_REPLY,New Discussion Reply","MODERATION,Discussion Moderation Notice","DEADLINE,Upcoming Deadline Reminder","ASSIGNMENT_DUE,Upcoming Deadline Reminder","CONTENT_RELEASE,New Course Content Released","EXAM_SCHEDULED,New Exam / Quiz Scheduled","UNKNOWN,Platform Notification"})
    void derivesDefaultTitles(String type, String title) {
        saveEcho();
        var result = service.notify(user(),type,NotificationPayload.of("hello"));
        assertEquals(title,result.getTitle()); assertEquals(type,result.getType());
        verifyNoInteractions(email);
    }
    @Test void mapPayloadNormalizesAndEmails() {
        saveEcho(); User u = user();
        var r = service.notify(u,"  ",Map.of("title"," Hi ","message"," message ","link"," /path "));
        assertEquals("SYSTEM",r.getType()); assertEquals("Hi",r.getTitle()); assertEquals("message",r.getMessage());
        verify(email).sendNotificationEmail(u.getEmail(),u.getName(),"SYSTEM","Hi","message","/path");
        assertEquals("/path",r.getLink());
        var noMail = service.notify(u,null,Map.of("message","next","sendEmail",false));
        assertNull(noMail.getLink()); assertEquals("SYSTEM",noMail.getType());
        verifyNoMoreInteractions(email);
    }
    @Test void optionalEmailDependenciesAndQuickOverload() {
        saveEcho(); User u = user(); u.setEmail(null);
        assertNotNull(service.notify(u,"system","hello","   "));
        verifyNoInteractions(email);
        assertNotNull(new NotificationService(repo,users,null).notify(user(),"system",new NotificationPayload("","hello","",true)));
    }
    @Test void batchSkipsInvalidUsersAndSupportsNullIterable() {
        saveEcho();
        assertTrue(service.notifyUsers(null,"system",NotificationPayload.of("hello")).isEmpty());
        assertEquals(1,service.notifyUsers(Arrays.asList(null,new User(),user()),"system",NotificationPayload.of("hello")).size());
        verify(repo).save(any(Notification.class));
    }
    @Test void listingAndReadOperationsRequireIdentity() {
        assertThrows(InvalidCredentialsException.class, () -> service.getUserNotifications(null,true));
        assertThrows(InvalidCredentialsException.class, () -> service.getUserNotifications(new User(),false));
        assertThrows(InvalidCredentialsException.class, () -> service.getUnreadCount(null));
        assertThrows(InvalidCredentialsException.class, () -> service.getUnreadCount(new User()));
        assertThrows(InvalidCredentialsException.class, () -> service.markAsRead(null,2));
        assertThrows(InvalidCredentialsException.class, () -> service.markAsRead(new User(),2));
        assertThrows(InvalidCredentialsException.class, () -> service.markAllAsRead(null));
        assertThrows(InvalidCredentialsException.class, () -> service.markAllAsRead(new User()));
        assertThrows(IllegalArgumentException.class, () -> service.markAsRead(user(),null));
        verifyNoInteractions(repo);
    }
    @Test void listsBothModesAndDoesNotResaveReadNotification() {
        User u = user(); Notification n = new Notification(u,"SYSTEM","title","message",null); n.setRead(true);
        when(repo.findUnreadByUserIdOrderByCreatedAtDesc(1)).thenReturn(List.of());
        when(repo.findByUserIdOrderByCreatedAtDesc(1)).thenReturn(List.of(n));
        when(repo.findByIdAndUserId(2,1)).thenReturn(Optional.of(n));
        assertTrue(service.getUserNotifications(u,true).isEmpty());
        assertEquals(1,service.getUserNotifications(u,false).size());
        assertTrue(service.markAsRead(u,2).isRead());
        verify(repo,never()).save(any());
    }
}
