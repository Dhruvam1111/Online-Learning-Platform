package com.olp.service;

import com.olp.entity.*;
import com.olp.repository.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PendingGradingAlertServiceBatch57Test {
    private final QuizAttemptAnswerRepository answers = mock(QuizAttemptAnswerRepository.class);
    private final AssignmentSubmissionRepository submissions = mock(AssignmentSubmissionRepository.class);
    private final PendingGradingAlertRepository alerts = mock(PendingGradingAlertRepository.class);
    private final CourseRepository courses = mock(CourseRepository.class);
    private final CourseInstructorRepository instructors = mock(CourseInstructorRepository.class);
    private final PendingGradingAlertService service = new PendingGradingAlertService(answers, submissions, alerts, courses, instructors, mock(UserRepository.class), mock(AssignmentService.class));
    private Course course() {
        Course c = mock(Course.class);
        when(c.getId()).thenReturn(10);
        when(c.getTitle()).thenReturn("Networks");
        return c;
    }
    private User instructor() {
        User u = new User("Teacher", "teacher@example.test", "hash", "instructor", "active");
        u.setId(7);
        return u;
    }
    @Test void submissionWithoutInstructorsCreatesNoAlert() {
        Course c = course();
        when(courses.findById(10)).thenReturn(Optional.of(c));
        when(instructors.findByCourseIdWithInstructor(10)).thenReturn(null);
        assertTrue(service.triggerNewSubmissionAlert(10, "Quiz", "Student").isEmpty());
        verifyNoInteractions(alerts, answers, submissions);
    }
    @Test void missingSubmissionNamesUseDefaults() {
        Course c = course();
        when(c.getInstructor()).thenReturn(instructor());
        when(courses.findById(10)).thenReturn(Optional.of(c));
        when(alerts.save(any(PendingGradingAlert.class))).thenAnswer(i -> i.getArgument(0));
        var result = service.triggerNewSubmissionAlert(10, null, null);
        assertEquals(1, result.size());
        assertTrue(result.get(0).getTitle().endsWith("Item"));
        assertTrue(result.get(0).getMessage().contains("A student submitted 'work'"));
    }
    @Test void noPendingWorkSkipsDigest() {
        Course c = course();
        when(courses.findAll()).thenReturn(List.of(c));
        assertEquals(0, service.sendDailyReminderDigests());
        verifyNoInteractions(alerts);
    }
    @Test void nullOwnedAndCollaborationListsAreHandled() {
        when(courses.findByInstructorId(7)).thenReturn(null);
        when(instructors.findByInstructorId(7)).thenReturn(null);
        var result = service.getPendingGradingCount(instructor());
        assertEquals(0L, result.getTotalPendingCount());
        assertTrue(result.getCourses().isEmpty());
    }
    @Test void collaboratorCanAccessCourseWithoutOwner() {
        Course c = course();
        when(courses.findById(10)).thenReturn(Optional.of(c));
        when(instructors.existsByCourseIdAndInstructorId(10,7)).thenReturn(true);
        assertSame(c, service.verifyCourseAccess(10,instructor()));
    }
}
