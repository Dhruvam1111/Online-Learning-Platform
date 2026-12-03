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
class QuizAttemptServiceBatch212Test {

    final QuizAttemptRepository attempts=mock(QuizAttemptRepository.class);final QuizQuestionRepository links=mock(QuizQuestionRepository.class);final AutoGradingService grading=mock(AutoGradingService.class);
    final QuizAttemptService service=new QuizAttemptService(mock(QuizRepository.class),links,attempts,mock(EnrollmentRepository.class),mock(UserRepository.class),mock(QuizService.class),grading,mock(QuizAttemptAnswerRepository.class));
    void check(java.math.BigDecimal tolerance,java.math.BigDecimal custom,java.math.BigDecimal expected){User student=new User();student.setId(212);student.setRole("student");student.setAccountStatus("active");Quiz q=new Quiz();q.setId(213);q.setNumericTolerance(tolerance);QuizAttempt a=new QuizAttempt();a.setId(214);a.setQuiz(q);a.setStudent(student);a.setStatus(QuizAttemptStatus.IN_PROGRESS);LocalDateTime now=LocalDateTime.of(2030,1,1,12,0);a.setStartedAt(now.minusMinutes(1));a.setExpiresAt(now.plusMinutes(1));service.setClock(Clock.fixed(now.toInstant(ZoneOffset.UTC),ZoneOffset.UTC));when(attempts.findByIdAndQuizId(214,213)).thenReturn(Optional.of(a));when(attempts.save(a)).thenReturn(a);QuizEvaluationSummary summary=new QuizEvaluationSummary();summary.setTotalAwardedMarks(java.math.BigDecimal.ONE);when(grading.evaluateQuizSubmission(eq(q),anyList(),anyList(),any(GradingPolicy.class))).thenReturn(summary);QuizSubmissionRequest req=new QuizSubmissionRequest(List.of(new QuestionAnswerSubmission(215,"12")));GradingPolicy policy=new GradingPolicy(false,false,custom);req.setPolicy(policy);var result=service.submitQuizAttempt(student,213,214,req);assertEquals(expected,policy.getCustomTolerance());assertSame(summary,result.getEvaluationSummary());assertEquals(QuizAttemptStatus.SUBMITTED,a.getStatus());verify(grading).evaluateQuizSubmission(eq(q),anyList(),eq(req.getAnswers()),same(policy));verify(attempts).save(a);}
    @Test void quizToleranceFillsMissingCustomTolerance(){check(new java.math.BigDecimal("0.25"),null,new java.math.BigDecimal("0.25"));}
    @Test void explicitToleranceIsPreserved(){check(new java.math.BigDecimal("0.25"),java.math.BigDecimal.ONE,java.math.BigDecimal.ONE);}
    @Test void zeroQuizToleranceDoesNotOverridePolicy(){check(java.math.BigDecimal.ZERO,null,null);}

}
