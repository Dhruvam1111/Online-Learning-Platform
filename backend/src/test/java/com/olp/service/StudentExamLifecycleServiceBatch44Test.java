package com.olp.service;

import com.olp.dto.StudentExamAnswerRequest;
import com.olp.entity.*;
import com.olp.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentExamLifecycleServiceBatch44Test {
    @Mock StudentExamReadRepository exams;
    @Mock StudentExamAttemptReadRepository attempts;
    @Mock ExamAttemptAnswerRepository answers;
    @Mock ExamQuestionRepository examQuestions;
    @Mock QuestionRepository questions;
    @Mock ExamService existing;
    StudentExamLifecycleService service;
    User student;
    Exam exam;
    ExamAttempt attempt;

    @BeforeEach
    void setup() {
        service = new StudentExamLifecycleService(exams, attempts, answers, examQuestions, questions, existing);
        service.setClock(Clock.fixed(Instant.parse("2026-11-28T10:00:00Z"), ZoneOffset.UTC));
        student = mock(User.class);
        lenient().when(student.getId()).thenReturn(10);
        lenient().when(student.getRole()).thenReturn("student");
        exam = mock(Exam.class);
        lenient().when(exam.getId()).thenReturn(100);
        LocalDateTime utcNow = LocalDateTime.of(2026, 11, 28, 10, 0, 0);
        attempt = new ExamAttempt(exam, student, 1, utcNow.minusMinutes(1), utcNow.plusMinutes(10));
        attempt.setId(50);
    }



    @Test void rejectsNonStudentBeforeReadingExams() {
        assertThrows(AccessDeniedException.class,()->service.list(null,"ALL"));
        verifyNoInteractions(exams);
    }
    @Test void delegatesEligibilityAndStart() {
        service.eligibility(student,100); service.start(student,100);
        verify(existing).checkEligibility(student,100); verify(existing).startExam(student,100);
    }
    @Test void invalidStateRejectedBeforeQuery() {
        assertEquals(400,assertThrows(ResponseStatusException.class,()->service.list(student,"unknown")).getStatusCode().value());
        verifyNoInteractions(exams);
    }
    private Exam windowExam(int id,String status,LocalDateTime start,LocalDateTime end) {
        Exam e = new Exam(); e.setId(id); e.setStatus(status); e.setStartWindow(start); e.setEndWindow(end);
        Course c = new Course(); c.setId(7); e.setCourse(c); e.setTitle("Exam "+id); return e;
    }
    @Test void listFiltersByStateAndExcludesDraftAndCancelled() {
        var now = LocalDateTime.of(2026,11,28,10,0);
        when(exams.findEnrolledExams(10)).thenReturn(List.of(windowExam(1,"PUBLISHED",now.plusHours(1),now.plusHours(2)),windowExam(2,"PUBLISHED",now.minusHours(1),now.plusHours(1)),windowExam(3,"PUBLISHED",now.minusHours(2),now),windowExam(4,"DRAFT",now,now.plusHours(1)),windowExam(5,"CANCELLED",now,now.plusHours(1))));
        assertEquals(3,service.list(student,null).size());
        assertEquals("UPCOMING",service.list(student,"upcoming").get(0).state());
        assertEquals("ONGOING",service.list(student,"ongoing").get(0).state());
        assertEquals("COMPLETED",service.list(student,"completed").get(0).state());
    }
    @Test void missingOrOversizedAnswerRejected() {
        when(attempts.findLocked(50)).thenReturn(Optional.of(attempt));
        assertEquals(400,assertThrows(ResponseStatusException.class,()->service.save(student,50,null)).getStatusCode().value());
        assertEquals(400,assertThrows(ResponseStatusException.class,()->service.save(student,50,new StudentExamAnswerRequest(4,"x".repeat(20001)))).getStatusCode().value());
        verifyNoInteractions(answers);
    }
    @Test void activeAttemptCanBeRead() {
        when(attempts.findLocked(50)).thenReturn(Optional.of(attempt)); when(answers.findAnswers(50)).thenReturn(List.of());
        assertEquals("IN_PROGRESS",service.attempt(student,50).status());
        verify(attempts,never()).save(any());
    }

}
