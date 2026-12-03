package com.olp.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import java.util.*;
import java.time.*;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StudyScheduleServiceBatch76Test {
    private final StudyScheduleRepository schedules = mock(StudyScheduleRepository.class);
    private final EnrollmentRepository enrollments = mock(EnrollmentRepository.class);
    private final CourseRepository courses = mock(CourseRepository.class);
    private final StudyScheduleService service = new StudyScheduleService(schedules, enrollments, courses,
            mock(LectureRepository.class), mock(LectureProgressRepository.class),
            mock(ExamRepository.class), mock(AssignmentRepository.class));
    private User student() { User u = new User("Student", "s@example.com", "hash", "student", "active"); u.setId(3); return u; }
    @Test void allOperationsRequireAuthentication() {
        assertThrows(InvalidCredentialsException.class, () -> service.createCustomItem(null, new StudyScheduleRequest()));
        assertThrows(InvalidCredentialsException.class, () -> service.markItemCompleted(null, 1, true));
        assertThrows(InvalidCredentialsException.class, () -> service.deleteItem(null, 1));
        assertThrows(InvalidCredentialsException.class, () -> service.generatePersonalizedSchedule(null, null));
        verifyNoInteractions(schedules);
    }
    @Test void customItemRequiresValidTitleAndDates() {
        StudyScheduleRequest req = new StudyScheduleRequest();
        assertThrows(IllegalArgumentException.class, () -> service.createCustomItem(student(), req));
        req.setTitle("Review");
        assertThrows(IllegalArgumentException.class, () -> service.createCustomItem(student(), req));
        req.setScheduledStart(LocalDateTime.of(2026,12,2,10,0));
        assertThrows(IllegalArgumentException.class, () -> service.createCustomItem(student(), req));
        req.setScheduledEnd(req.getScheduledStart().minusHours(1));
        assertThrows(IllegalArgumentException.class, () -> service.createCustomItem(student(), req));
        verifyNoInteractions(schedules);
    }
    @Test void customItemSuppliesDefaultsWhenOptionalFieldsAreNull() {
        StudyScheduleRequest req = new StudyScheduleRequest(); req.setTitle("  Review  ");
        req.setScheduledStart(LocalDateTime.of(2026,12,2,10,0)); req.setScheduledEnd(req.getScheduledStart().plusHours(1));
        req.setItemType(null); req.setPriority(null); req.setTimeZone(null);
        when(schedules.save(any(StudySchedule.class))).thenAnswer(i -> i.getArgument(0));
        StudyScheduleResponse result = service.createCustomItem(student(), req);
        assertEquals("Review", result.getTitle()); assertEquals("CUSTOM", result.getItemType());
        assertEquals("MEDIUM", result.getPriority()); assertEquals("UTC", result.getTimeZone());
    }
    @Test void missingAndOtherStudentsItemsCannotBeModified() {
        User student = student();
        when(schedules.findById(9)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.markItemCompleted(student,9,true));
        assertThrows(ResourceNotFoundException.class, () -> service.deleteItem(student,9));
        StudySchedule item = mock(StudySchedule.class); User other = student(); other.setId(4);
        when(item.getStudent()).thenReturn(other); when(schedules.findById(9)).thenReturn(Optional.of(item));
        assertThrows(AccessDeniedException.class, () -> service.markItemCompleted(student,9,true));
        assertThrows(AccessDeniedException.class, () -> service.deleteItem(student,9));
        verify(schedules, never()).delete(any(StudySchedule.class));
    }
    @Test void generatedScheduleSkipsEnrollmentWithoutCourse() {
        Enrollment enrollment = mock(Enrollment.class);
        when(enrollments.findByStudentId(3)).thenReturn(List.of(enrollment));
        assertTrue(service.generatePersonalizedSchedule(student(),null).isEmpty());
        StudyScheduleGenerateRequest request = new StudyScheduleGenerateRequest(); request.setDaysAhead(0);
        assertTrue(service.generatePersonalizedSchedule(student(),request).isEmpty());
    }
}
