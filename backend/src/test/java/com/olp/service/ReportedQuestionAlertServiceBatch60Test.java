package com.olp.service;

import com.olp.entity.*;
import com.olp.repository.*;
import com.olp.dto.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import java.util.*;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReportedQuestionAlertServiceBatch60Test {
    private final ReportedQuestionRepository reports = mock(ReportedQuestionRepository.class);
    private final CourseRepository courses = mock(CourseRepository.class);
    private final CourseInstructorRepository instructors = mock(CourseInstructorRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final ReportedQuestionAlertService service = new ReportedQuestionAlertService(reports,
            mock(StudentQuestionReportRepository.class), mock(QuestionRepository.class), mock(ExamRepository.class),
            mock(QuizRepository.class), courses, instructors, users,
            mock(org.springframework.context.ApplicationEventPublisher.class));

    private User instructor() {
        User user = mock(User.class);
        when(user.getId()).thenReturn(4);
        when(user.getRole()).thenReturn("instructor");
        return user;
    }
    @Test void nonStringPrincipalCanResolveByName() {
        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(new Object());
        when(auth.getName()).thenReturn("teacher@example.com");
        User user = instructor();
        when(users.findByEmail("teacher@example.com")).thenReturn(Optional.of(user));
        assertSame(user, service.resolveUser(auth));
        when(users.findByEmail("teacher@example.com")).thenReturn(Optional.empty());
        assertThrows(InvalidCredentialsException.class, () -> service.resolveUser(auth));
    }
    @Test void unsupportedPrincipalWithoutNameRejected() {
        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(new Object());
        assertThrows(InvalidCredentialsException.class, () -> service.resolveUser(auth));
    }
    @Test void unauthenticatedInboxRejected() {
        assertThrows(InvalidCredentialsException.class, () -> service.getInstructorInbox(null, null, null));
        verifyNoInteractions(reports);
    }
    @Test void instructorWithoutCoursesHasEmptyInbox() {
        when(courses.findByInstructorId(4)).thenReturn(List.of());
        when(instructors.findByInstructorId(4)).thenReturn(List.of());
        assertTrue(service.getInstructorInbox(instructor(), null, null).isEmpty());
        verifyNoInteractions(reports);
    }
    @Test void assignedCoursesDeduplicatedAndMissingCourseIgnored() {
        Course course = mock(Course.class);
        when(course.getId()).thenReturn(7);
        CourseInstructor mapping = mock(CourseInstructor.class);
        when(mapping.getCourse()).thenReturn(course);
        when(courses.findByInstructorId(4)).thenReturn(List.of(course));
        when(instructors.findByInstructorId(4)).thenReturn(List.of(mapping, mock(CourseInstructor.class)));
        assertEquals(Set.of(7), service.getAccessibleCourseIds(instructor()));
        when(reports.findByCourseIdInAndStatus(Set.of(7), ReportedQuestionStatus.PENDING)).thenReturn(List.of());
        assertTrue(service.getInstructorInbox(instructor(), null, ReportedQuestionStatus.PENDING).isEmpty());
        verify(reports).findByCourseIdInAndStatus(Set.of(7), ReportedQuestionStatus.PENDING);
    }
    @Test void adminCanFilterCourseInboxByStatus() {
        User admin = mock(User.class);
        when(admin.getRole()).thenReturn("admin");
        when(courses.findById(7)).thenReturn(Optional.of(mock(Course.class)));
        when(reports.findByCourseIdAndStatus(7, ReportedQuestionStatus.PENDING)).thenReturn(List.of());
        assertTrue(service.getInstructorInbox(admin, 7, ReportedQuestionStatus.PENDING).isEmpty());
        verify(reports).findByCourseIdAndStatus(7, ReportedQuestionStatus.PENDING);
    }
}
