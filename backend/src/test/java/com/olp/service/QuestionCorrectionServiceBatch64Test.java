package com.olp.service;

import com.olp.entity.*;
import com.olp.repository.*;
import com.olp.exception.InvalidCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import java.util.Optional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class QuestionCorrectionServiceBatch64Test {
    private final UserRepository users = mock(UserRepository.class);
    private final ReportedQuestionRepository reports = mock(ReportedQuestionRepository.class);
    private final CourseInstructorRepository instructors = mock(CourseInstructorRepository.class);
    private final QuestionCorrectionService service = new QuestionCorrectionService(
            reports, mock(QuestionRepository.class), mock(ExamRepository.class), mock(QuizRepository.class),
            mock(ExamQuestionRepository.class), mock(QuizQuestionRepository.class), mock(ExamAttemptRepository.class),
            mock(QuizAttemptRepository.class), mock(QuizAttemptAnswerRepository.class), mock(CourseRepository.class),
            instructors, users, mock(ResultVersionRepository.class), mock(CourseCompletionService.class),
            mock(ApplicationEventPublisher.class));

    @Test
    void missingAuthenticationAndPrincipalRejected() {
        assertThrows(InvalidCredentialsException.class, () -> service.resolveUser(null));
        assertThrows(InvalidCredentialsException.class, () -> service.resolveUser(mock(Authentication.class)));
        verifyNoInteractions(users);
    }
    @Test
    void stringPrincipalResolvedOrRejected() {
        User user = mock(User.class);
        when(users.findByEmail("teacher@example.com")).thenReturn(Optional.of(user));
        when(users.findByEmail("missing@example.com")).thenReturn(Optional.empty());
        assertSame(user, service.resolveUser(new UsernamePasswordAuthenticationToken("teacher@example.com", null)));
        assertThrows(InvalidCredentialsException.class, () -> service.resolveUser(new UsernamePasswordAuthenticationToken("missing@example.com", null)));
    }
    @Test
    void otherPrincipalUsesAuthenticationName() {
        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(new Object());
        when(auth.getName()).thenReturn("teacher@example.com");
        User user = mock(User.class);
        when(users.findByEmail("teacher@example.com")).thenReturn(Optional.of(user), Optional.empty());
        assertSame(user, service.resolveUser(auth));
        assertThrows(InvalidCredentialsException.class, () -> service.resolveUser(auth));
    }
    @Test
    void unnamedPrincipalRejected() {
        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(new Object());
        assertThrows(InvalidCredentialsException.class, () -> service.resolveUser(auth));
        verifyNoInteractions(users);
    }
    @Test
    void correctionRequiresAuthenticatedInstructor() {
        assertThrows(InvalidCredentialsException.class, () -> service.applyCorrection(null, 1, null));
        verifyNoInteractions(reports);
    }
    @Test
    void clockCanBeSetAndReset() {
        Clock fixed = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC);
        service.setClock(fixed);
        assertSame(fixed, ReflectionTestUtils.getField(service, "clock"));
        service.setClock(null);
        assertEquals(Clock.systemDefaultZone(), ReflectionTestUtils.getField(service, "clock"));
    }
    @Test
    void administratorAndMissingCourseAuthorization() {
        User admin = mock(User.class);
        Course course = mock(Course.class);
        when(admin.getRole()).thenReturn("ADMIN");
        assertFalse(service.isInstructorOfCourse(null, course));
        assertFalse(service.isInstructorOfCourse(admin, null));
        assertTrue(service.isInstructorOfCourse(admin, course));
        verifyNoInteractions(instructors);
    }
    @Test
    void ownerlessCourseRequiresInstructorAssociation() {
        User user = mock(User.class);
        Course course = mock(Course.class);
        when(user.getRole()).thenReturn("instructor");
        when(user.getId()).thenReturn(5);
        when(course.getId()).thenReturn(12);
        when(instructors.existsByCourseIdAndInstructorId(12, 5)).thenReturn(false, true);
        assertFalse(service.isInstructorOfCourse(user, course));
        assertTrue(service.isInstructorOfCourse(user, course));
    }
}
