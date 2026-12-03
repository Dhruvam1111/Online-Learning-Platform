package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import com.olp.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.mock.web.MockMultipartFile;
import org.mockito.ArgumentCaptor;
import java.util.*;
import java.time.*;
import java.sql.ResultSet;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class QuizAttemptServiceBatch164Test {

    final QuizAttemptRepository attempts=mock(QuizAttemptRepository.class);final QuizQuestionRepository links=mock(QuizQuestionRepository.class);final QuizAttemptAnswerRepository answers=mock(QuizAttemptAnswerRepository.class);final QuizAttemptService service=new QuizAttemptService(mock(QuizRepository.class),links,attempts,mock(EnrollmentRepository.class),mock(UserRepository.class),mock(QuizService.class),new AutoGradingService(),answers);
    final User student=new User();final Quiz quiz=new Quiz();final QuizAttempt attempt=new QuizAttempt();final LocalDateTime now=LocalDateTime.of(2030,1,1,12,0);
    void setup(){student.setId(1);student.setRole("student");student.setAccountStatus("active");quiz.setId(2);attempt.setId(3);attempt.setQuiz(quiz);attempt.setStudent(student);attempt.setStatus(QuizAttemptStatus.IN_PROGRESS);attempt.setStartedAt(now.minusMinutes(20));attempt.setExpiresAt(now.plusMinutes(10));service.setClock(Clock.fixed(now.toInstant(ZoneOffset.UTC),ZoneOffset.UTC));when(attempts.findByIdAndQuizId(3,2)).thenReturn(Optional.of(attempt));}
    @Test void expiredAttemptStatusPersistsExpiration(){setup();attempt.setExpiresAt(now.minusSeconds(1));when(attempts.save(attempt)).thenReturn(attempt);service.getQuizAttemptStatus(student,2,3);assertEquals(QuizAttemptStatus.EXPIRED,attempt.getStatus());assertEquals(now,attempt.getSubmittedAt());verify(attempts).save(attempt);}
    @Test void activeAttemptQuestionsRestoreSavedAnswersAndQuestionTolerance(){setup();Question q=new Question();q.setId(4);q.setQuestionText("Numerical");q.setNumericalTolerance(new java.math.BigDecimal("0.2"));QuizQuestion link=new QuizQuestion();link.setQuestion(q);QuizAttemptAnswer saved=new QuizAttemptAnswer();saved.setQuestion(q);saved.setSubmittedAnswer("12");when(links.findByQuizIdOrderByOrderIndexAsc(2)).thenReturn(List.of(link));when(answers.findByAttemptId(3)).thenReturn(List.of(saved,new QuizAttemptAnswer()));var rows=service.getAttemptQuestions(student,2,3);assertEquals(1,rows.size());assertEquals("12",rows.get(0).getSavedAnswer());assertEquals(new java.math.BigDecimal("0.2"),rows.get(0).getNumericalTolerance());}

}
