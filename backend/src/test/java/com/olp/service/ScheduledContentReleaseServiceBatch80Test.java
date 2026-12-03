package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.*;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ScheduledContentReleaseServiceBatch80Test {
    private final LectureMaterialRepository materials = mock(LectureMaterialRepository.class);
    private final LessonRepository lessons = mock(LessonRepository.class);
    private final ScheduledContentReleaseService service = new ScheduledContentReleaseService(materials, lessons, null, null, null);
    private User admin() { User user = mock(User.class); when(user.getRole()).thenReturn("admin"); return user; }
    @Test void missingMaterialRejectedForReadAndSchedule() {
        User user = admin(); when(materials.findById(99)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getMaterialReleaseSchedule(user,99));
        assertThrows(ResourceNotFoundException.class, () -> service.scheduleMaterialRelease(user,99,new ScheduleContentReleaseRequest()));
    }
    @Test void missingLessonRejectedForReadAndSchedule() {
        User user = admin(); when(lessons.findById(99)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getLessonReleaseSchedule(user,99));
        assertThrows(ResourceNotFoundException.class, () -> service.scheduleLessonRelease(user,99,new ScheduleContentReleaseRequest()));
    }
    @Test void deletedMaterialCannotBeScheduled() {
        User user = admin(); LectureMaterial material = mock(LectureMaterial.class);
        when(material.getDeletedAt()).thenReturn(java.time.LocalDateTime.of(2025,1,1,0,0));
        when(materials.findById(99)).thenReturn(Optional.of(material));
        assertThrows(ResourceNotFoundException.class, () -> service.scheduleMaterialRelease(user,99,new ScheduleContentReleaseRequest()));
    }
    @Test void nullPrincipalRejected() {
        assertThrows(AccessDeniedException.class, () -> service.resolveUser(mock(Authentication.class)));
    }
}
