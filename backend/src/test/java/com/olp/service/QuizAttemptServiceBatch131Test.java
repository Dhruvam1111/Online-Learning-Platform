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
class QuizAttemptServiceBatch131Test {

    final QuizAttemptRepository attempts=mock(QuizAttemptRepository.class);
    final QuizQuestionRepository links=mock(QuizQuestionRepository.class);
    final QuizAttemptAnswerRepository answers=mock(QuizAttemptAnswerRepository.class);
    final QuizAttemptService service=new QuizAttemptService(mock(QuizRepository.class),links,attempts,mock(EnrollmentRepository.class),mock(UserRepository.class),mock(QuizService.class),new AutoGradingService(),answers);
    @Test void answerForUnlinkedQuestionIsRejected(){User u=new User();u.setId(1);u.setRole("student");u.setAccountStatus("active");Quiz q=new Quiz();q.setId(2);QuizAttempt a=new QuizAttempt();a.setId(3);a.setQuiz(q);a.setStudent(u);a.setStatus(QuizAttemptStatus.IN_PROGRESS);LocalDateTime now=LocalDateTime.of(2030,1,1,12,0);a.setExpiresAt(now.plusMinutes(10));service.setClock(Clock.fixed(now.toInstant(ZoneOffset.UTC),ZoneOffset.UTC));when(attempts.findByIdAndQuizId(3,2)).thenReturn(Optional.of(a));when(links.findByQuizIdOrderByOrderIndexAsc(2)).thenReturn(List.of());assertEquals("Question not found in quiz: 4",assertThrows(ResourceNotFoundException.class,()->service.saveAttemptAnswer(u,2,3,new SaveAnswerRequest(4,"B"))).getMessage());verifyNoInteractions(answers);}
    @Test void timerUsesAvailabilityDeadlineWhenNoAttemptDeadlineExists(){Quiz q=new Quiz();QuizAttempt a=new QuizAttempt();LocalDateTime now=LocalDateTime.of(2030,1,1,12,0);q.setAvailableUntil(now.minusSeconds(1));assertTrue(service.isAttemptExpired(q,a,now));q.setAvailableUntil(now);assertFalse(service.isAttemptExpired(q,a,now));}

}
