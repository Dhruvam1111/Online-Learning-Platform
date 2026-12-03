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

class ReportedQuestionReviewServiceBatch50CoverageTest {
    private final ReportedQuestionRepository reports = mock(ReportedQuestionRepository.class);
    private final CourseRepository courses = mock(CourseRepository.class);
    private final CourseInstructorRepository instructors = mock(CourseInstructorRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final ReportedQuestionReviewService service = new ReportedQuestionReviewService(reports,mock(StudentQuestionReportRepository.class),mock(QuestionRepository.class),mock(ExamRepository.class),mock(QuizRepository.class),mock(ExamAttemptRepository.class),mock(QuizAttemptRepository.class),courses,instructors,users,mock(ApplicationEventPublisher.class));
    private User user(String role) { User u = mock(User.class); when(u.getRole()).thenReturn(role); when(u.getId()).thenReturn(1); return u; }
    @Test void resolvesPrincipalAndEmail() {
        Authentication auth = mock(Authentication.class); User u = user("instructor");
        when(auth.getPrincipal()).thenReturn(u); assertSame(u,service.resolveUser(auth));
        when(auth.getPrincipal()).thenReturn("email"); when(users.findByEmail("email")).thenReturn(Optional.of(u));
        assertSame(u,service.resolveUser(auth));
        when(users.findByEmail("email")).thenReturn(Optional.empty());
        assertThrows(InvalidCredentialsException.class, () -> service.resolveUser(auth));
    }
    @Test void resolvesNonUserPrincipalByAuthenticationName() {
        Authentication auth = mock(Authentication.class); User u = user("instructor");
        when(auth.getPrincipal()).thenReturn(new Object()); when(auth.getName()).thenReturn("email");
        when(users.findByEmail("email")).thenReturn(Optional.of(u)); assertSame(u,service.resolveUser(auth));
        when(auth.getName()).thenReturn(null); assertThrows(InvalidCredentialsException.class, () -> service.resolveUser(auth));
        assertThrows(InvalidCredentialsException.class, () -> service.resolveUser(null));
    }
    @Test void noAccessibleCoursesReturnsEmptyWithoutQueryingReports() {
        assertTrue(service.getReportedQuestions(user("instructor"),null,null,null,null).isEmpty());
        verifyNoInteractions(reports);
    }
    @Test void missingCourseRejected() {
        assertThrows(ResourceNotFoundException.class, () -> service.getReportedQuestions(user("instructor"),99,null,null,null));
    }
    @Test void unauthenticatedOperationsRejected() {
        assertThrows(InvalidCredentialsException.class, () -> service.getReportedQuestions(null,null,null,null,null));
        assertThrows(InvalidCredentialsException.class, () -> service.getReportDetails(null,1));
        assertThrows(InvalidCredentialsException.class, () -> service.getAffectedAttemptsCount(null,1));
        assertThrows(InvalidCredentialsException.class, () -> service.reviewReportedQuestion(null,1,null));
    }
    @Test void adminAndNullCourseAccess() {
        assertTrue(service.isInstructorOfCourse(user("admin"),mock(Course.class)));
        assertFalse(service.isInstructorOfCourse(null,mock(Course.class)));
        assertFalse(service.isInstructorOfCourse(user("instructor"),null));
        assertEquals(0L,service.calculateAffectedAttempts(null,1,1));
    }

}
