package com.olp.service;

import com.olp.dto.CourseProgressResponse;
import com.olp.controller.StudentPerformanceController;
import org.springframework.security.access.prepost.PreAuthorize;
import com.olp.dto.StudentPerformanceDtos.*;
import com.olp.entity.*;
import com.olp.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentPerformanceServiceBatch43Test {
    @Mock StudentPerformanceReadRepository read;
    @Mock UserRepository users;
    @Mock CourseProgressService progress;
    @Mock QuizAttemptAnswerRepository quizAnswers;
    @Mock ExamAttemptAnswerRepository examAnswers;
    @Mock ExamQuestionRepository examQuestions;
    @InjectMocks StudentPerformanceService service;

    private User student() {
        User u = new User(); u.setId(5); u.setRole("STUDENT"); return u;
    }
    private Course course() {
        Course c = new Course(); c.setId(22); c.setTitle("Networks"); return c;
    }
    private QuizAttempt quizAttempt(boolean published) {
        Quiz q = new Quiz(); q.setId(12); q.setCourse(course()); q.setTitle("Quiz A");
        q.setTotalMarks(new BigDecimal("20")); q.setResultsPublished(published);
        QuizAttempt a = new QuizAttempt(); a.setId(55); a.setQuiz(q);
        a.setSubmittedAt(LocalDateTime.of(2026,11,1,10,0));
        a.setObtainedMarks(new BigDecimal("15")); a.setIsPublished(published);
        return a;
    }
    private ExamAttempt examAttempt(boolean published) {
        Exam e = new Exam(); e.setId(13); e.setCourse(course()); e.setTitle("Final");
        e.setMaxMarks(new BigDecimal("100")); e.setResultsPublished(published);
        ExamAttempt a = new ExamAttempt(); a.setId(56); a.setExam(e);
        a.setSubmittedAt(LocalDateTime.of(2026,11,2,10,0));
        a.setObtainedMarks(new BigDecimal("80")); a.setIsPublished(published);
        return a;
    }
    private void emptyHistory() {
        when(read.exams(5)).thenReturn(List.of());
        when(read.quizzes(5)).thenReturn(List.of());
        when(read.assignments(5)).thenReturn(List.of());
    }



    @Test void emailPrincipalResolvesStudent() {
        User u = student();
        when(users.findByEmail("student@example.com")).thenReturn(Optional.of(u));
        assertSame(u, service.resolveStudent(new UsernamePasswordAuthenticationToken("student@example.com", "", List.of())));
    }
    @Test void unauthenticatedOrUnknownPrincipalRejected() {
        assertThrows(com.olp.exception.InvalidCredentialsException.class, () -> service.resolveStudent(null));
        assertThrows(com.olp.exception.InvalidCredentialsException.class, () -> service.resolveStudent(new UsernamePasswordAuthenticationToken("student@example.com", "")));
        when(users.findByEmail("unknown@example.com")).thenReturn(Optional.empty());
        assertThrows(com.olp.exception.InvalidCredentialsException.class, () -> service.resolveStudent(new UsernamePasswordAuthenticationToken("unknown@example.com", "", List.of())));
    }
    @Test void publishedAssignmentAppearsInHistory() {
        Assignment a = new Assignment(); a.setId(90); a.setCourse(course()); a.setTitle("Lab");
        a.setMaxMarks(new BigDecimal("40")); a.setResultsPublished(true); a.setResultsWithheld(false);
        AssignmentSubmission s = new AssignmentSubmission(); s.setId(91); s.setAssignment(a);
        s.setSubmittedAt(LocalDateTime.of(2026,11,3,10,0)); s.setIsPublished(true); s.setAwardedMarks(new BigDecimal("30"));
        when(read.exams(5)).thenReturn(List.of()); when(read.quizzes(5)).thenReturn(List.of());
        when(read.assignments(5)).thenReturn(List.of(s));
        var rows = service.history(student(), null);
        assertEquals(1, rows.size()); assertEquals("ASSIGNMENT", rows.get(0).type());
        assertEquals(75.0, rows.get(0).percentage().doubleValue(), 0.001);
        a.setResultsWithheld(true);
        assertTrue(service.history(student(), null).isEmpty());
    }
    @Test void examTopicUsesDefaultMarksWhenMappingMissing() {
        ExamAttempt a = examAttempt(true);
        Question q = mock(Question.class); when(q.getId()).thenReturn(19); when(q.getTopic()).thenReturn("Routing"); when(q.getDefaultMarks()).thenReturn(BigDecimal.TEN);
        ExamAttemptAnswer answer = mock(ExamAttemptAnswer.class); when(answer.getQuestion()).thenReturn(q); when(answer.getMarksAwarded()).thenReturn(new BigDecimal("4"));
        when(read.quizzes(5)).thenReturn(List.of()); when(read.exams(5)).thenReturn(List.of(a));
        when(examAnswers.findAnswers(56)).thenReturn(List.of(answer));
        when(examQuestions.findByExamIdAndQuestionId(13,19)).thenReturn(Optional.empty());
        var topics = service.topics(student(), null);
        assertEquals(1, topics.size()); assertEquals("Routing", topics.get(0).topic()); assertEquals(40.0, topics.get(0).percentage(), 0.001);
        assertTrue(topics.get(0).needsPractice());
    }
    @Test void unknownCourseCannotExposePerformance() {
        when(read.existsByStudentIdAndCourseId(5,99)).thenReturn(false);
        assertThrows(AccessDeniedException.class, () -> service.history(student(),99));
        assertThrows(AccessDeniedException.class, () -> service.topics(student(),99));
        verify(read,never()).quizzes(anyInt());
    }

}
