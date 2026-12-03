package com.olp.service;

import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.exception.*;
import com.olp.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.context.ApplicationEventPublisher;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class ScheduledContentReleaseServiceBatch50CoverageTest {
    private final LectureMaterialRepository materials = mock(LectureMaterialRepository.class);
    private final LessonRepository lessons = mock(LessonRepository.class);
    private final CourseInstructorRepository instructors = mock(CourseInstructorRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final ScheduledContentReleaseService service = new ScheduledContentReleaseService(materials,lessons,instructors,users,events);
    private User user(String role) { User u = mock(User.class); when(u.getRole()).thenReturn(role); return u; }
    @Test void resolveUserViaPrincipalOrRepository() {
        var auth = mock(Authentication.class); User u = user("instructor");
        when(auth.getPrincipal()).thenReturn(u); assertSame(u,service.resolveUser(auth));
        when(auth.getPrincipal()).thenReturn("email"); when(auth.getName()).thenReturn("email");
        when(users.findByEmail("email")).thenReturn(Optional.of(u)); assertSame(u,service.resolveUser(auth));
        when(users.findByEmail("email")).thenReturn(Optional.empty()); assertThrows(ResourceNotFoundException.class, () -> service.resolveUser(auth));
        assertThrows(AccessDeniedException.class, () -> service.resolveUser(null));
    }
    @Test void emptyManualScanPublishesNothing() {
        assertEquals(0,service.triggerContentReleaseScan());
        verify(materials).findDueUnreleasedMaterials(any(LocalDateTime.class));
        verify(lessons).findDueUnreleasedLessons(any(LocalDateTime.class));
        verifyNoInteractions(events);
    }
    @Test void nullIdsAndRequestsRejected() {
        User u = user("instructor");
        assertThrows(IllegalArgumentException.class, () -> service.scheduleMaterialRelease(u,null,null));
        assertThrows(IllegalArgumentException.class, () -> service.scheduleMaterialRelease(u,1,null));
        assertThrows(IllegalArgumentException.class, () -> service.scheduleLessonRelease(u,null,null));
        assertThrows(IllegalArgumentException.class, () -> service.scheduleLessonRelease(u,1,null));
        verifyNoInteractions(materials,lessons);
    }
    @Test void unauthorizedUsersCannotReadSchedule() {
        assertThrows(AccessDeniedException.class, () -> service.getMaterialReleaseSchedule(null,1));
        assertThrows(AccessDeniedException.class, () -> service.getLessonReleaseSchedule(user("student"),1));
        verifyNoInteractions(materials,lessons);
    }
    @Test void missingCourseHierarchyRejected() {
        var lesson = mock(Lesson.class);
        when(lessons.findById(1)).thenReturn(Optional.of(lesson));
        assertThrows(ResourceNotFoundException.class, () -> service.getLessonReleaseSchedule(user("admin"),1));
        var material = mock(LectureMaterial.class);
        when(materials.findById(2)).thenReturn(Optional.of(material));
        assertThrows(ResourceNotFoundException.class, () -> service.getMaterialReleaseSchedule(user("admin"),2));
    }

}
