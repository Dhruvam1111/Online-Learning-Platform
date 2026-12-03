package com.olp.service;
import com.olp.entity.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StudentNotificationServiceBatch39Test {
    private final StudentNotificationRepository repo = mock(StudentNotificationRepository.class);
    private final EnrollmentRepository enroll = mock(EnrollmentRepository.class);
    private final StudentNotificationService service = new StudentNotificationService(repo,enroll);
    private User user(int id) { User u = new User(); u.setId(id); return u; }
    @Test void nullUserIsRejected() {
        assertThrows(InvalidCredentialsException.class, () -> service.getStudentNotifications(null,true));
        assertThrows(InvalidCredentialsException.class, () -> service.getUnreadCount(null));
        assertThrows(InvalidCredentialsException.class, () -> service.markAsRead(null,1));
        assertThrows(InvalidCredentialsException.class, () -> service.markAllAsRead(null));
        verifyNoInteractions(repo);
    }
    @Test void unreadAndNullModesUseCorrectQueries() {
        User u = user(1);
        when(repo.findUnreadByStudentId(1)).thenReturn(List.of(new StudentNotification(u,null,"EXAM","Exam","Tomorrow",null,null)));
        when(repo.findByStudentIdOrderByCreatedAtDesc(1)).thenReturn(List.of());
        assertEquals("Exam",service.getStudentNotifications(u,true).get(0).getTitle());
        assertTrue(service.getStudentNotifications(u,null).isEmpty());
        verify(repo).findUnreadByStudentId(1); verify(repo).findByStudentIdOrderByCreatedAtDesc(1);
    }
    @Test void missingAndForeignNotificationsCannotBeRead() {
        when(repo.findById(1)).thenReturn(Optional.empty());
        when(repo.findById(2)).thenReturn(Optional.of(new StudentNotification(user(2),null,"EXAM","Exam","Tomorrow",null,null)));
        assertThrows(ResourceNotFoundException.class, () -> service.markAsRead(user(1),1));
        assertThrows(AccessDeniedException.class, () -> service.markAsRead(user(1),2));
        verify(repo,never()).save(any());
    }
    @Test void createsNotificationOnlyForPresentStudent() {
        assertNull(service.createNotification(null,null,"EXAM","Title","Message",2,"/exam"));
        when(repo.save(any(StudentNotification.class))).thenAnswer(i -> i.getArgument(0));
        User u = user(1);
        var n = service.createNotification(u,null,"EXAM","Title","Message",2,"/exam");
        assertSame(u,n.getStudent()); assertEquals("Message",n.getMessage());
        verify(repo).save(any(StudentNotification.class));
    }
    @Test void broadcastsOnlyToEnrollmentsWithStudents() {
        assertTrue(service.notifyEnrolledStudents(null,"EXAM","Title","Message",2,"/exam").isEmpty());
        Course c = new Course(); c.setId(7);
        User u = user(1);
        when(enroll.findByCourseId(7)).thenReturn(List.of(new Enrollment(u,c),new Enrollment()));
        when(repo.saveAll(anyList())).thenAnswer(i -> i.getArgument(0));
        var result = service.notifyEnrolledStudents(c,"EXAM","Title","Message",2,"/exam");
        assertEquals(1,result.size()); assertSame(u,result.get(0).getStudent()); assertSame(c,result.get(0).getCourse());
    }
}
