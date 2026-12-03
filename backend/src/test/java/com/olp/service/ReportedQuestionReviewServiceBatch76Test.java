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

class ReportedQuestionReviewServiceBatch76Test {
    private final CourseRepository courses = mock(CourseRepository.class);
    private final CourseInstructorRepository associations = mock(CourseInstructorRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final ExamRepository exams = mock(ExamRepository.class);
    private final QuizRepository quizzes = mock(QuizRepository.class);
    private final ReportedQuestionReviewService service = new ReportedQuestionReviewService(
            mock(ReportedQuestionRepository.class), mock(StudentQuestionReportRepository.class), mock(QuestionRepository.class),
            exams, quizzes, mock(ExamAttemptRepository.class), mock(QuizAttemptRepository.class), courses, associations,
            users, mock(org.springframework.context.ApplicationEventPublisher.class));
    @Test void authenticationWithNoNameIsRejected() {
        Authentication auth = mock(Authentication.class); when(auth.getPrincipal()).thenReturn(new Object());
        assertThrows(InvalidCredentialsException.class, () -> service.resolveUser(auth));
        verifyNoInteractions(users);
    }
    @Test void inaccessibleCourseAssociationsAreSkipped() {
        User instructor = new User("Instructor", "i@example.com", "hash", "instructor", "active"); instructor.setId(7);
        Course c = mock(Course.class); when(c.getId()).thenReturn(12);
        CourseInstructor missing = mock(CourseInstructor.class); CourseInstructor valid = mock(CourseInstructor.class);
        when(valid.getCourse()).thenReturn(c);
        when(courses.findByInstructorId(7)).thenReturn(List.of(c));
        when(associations.findByInstructorId(7)).thenReturn(List.of(missing,valid));
        assertEquals(Set.of(12), service.getAccessibleCourseIds(instructor));
    }
    @Test void unknownAssessmentsUseFallbackTitles() {
        when(exams.findById(8)).thenReturn(Optional.empty()); when(quizzes.findById(9)).thenReturn(Optional.empty());
        assertEquals("Exam #8", ReflectionTestUtils.invokeMethod(service,"getAssessmentTitle", AssessmentType.EXAM,8));
        assertEquals("Quiz #9", ReflectionTestUtils.invokeMethod(service,"getAssessmentTitle", AssessmentType.QUIZ,9));
        assertEquals("null #10", ReflectionTestUtils.invokeMethod(service,"getAssessmentTitle", null,10));
    }
    @Test void nullClockResetsToSystemClock() {
        service.setClock(null);
        assertEquals(Clock.systemDefaultZone(), ReflectionTestUtils.getField(service,"clock"));
    }
}
