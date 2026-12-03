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
class QuizAttemptServiceBatch174Test {

    final QuizAttemptRepository attempts=mock(QuizAttemptRepository.class);final QuizQuestionRepository links=mock(QuizQuestionRepository.class);
    final QuizAttemptService service=new QuizAttemptService(mock(QuizRepository.class),links,attempts,mock(EnrollmentRepository.class),mock(UserRepository.class),mock(QuizService.class),new AutoGradingService(),mock(QuizAttemptAnswerRepository.class));
    final User student=new User();final Quiz quiz=new Quiz();final QuizAttempt attempt=new QuizAttempt();
    void setup(QuizAttemptStatus status){student.setId(71);student.setRole("student");student.setAccountStatus("active");quiz.setId(72);attempt.setId(73);attempt.setQuiz(quiz);attempt.setStudent(student);attempt.setStatus(status);when(attempts.findByIdAndQuizId(73,72)).thenReturn(Optional.of(attempt));}
    @Test void submittedAttemptCannotBeSubmittedAgain(){setup(QuizAttemptStatus.SUBMITTED);assertEquals("Quiz attempt is already SUBMITTED",assertThrows(IllegalStateException.class,()->service.submitQuizAttempt(student,72,73)).getMessage());verify(attempts,never()).save(any());verifyNoInteractions(links);}
    @Test void expiredAttemptCannotAcceptAnotherAnswer(){setup(QuizAttemptStatus.EXPIRED);SaveAnswerRequest req=new SaveAnswerRequest();req.setQuestionId(74);assertEquals("Quiz attempt is already EXPIRED",assertThrows(IllegalStateException.class,()->service.saveAttemptAnswer(student,72,73,req)).getMessage());verifyNoInteractions(links);verify(attempts,never()).save(any());}

}
