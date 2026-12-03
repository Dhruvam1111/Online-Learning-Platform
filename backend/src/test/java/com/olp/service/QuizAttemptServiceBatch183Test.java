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
class QuizAttemptServiceBatch183Test {

    final QuizRepository quizzes=mock(QuizRepository.class);final QuizAttemptRepository attempts=mock(QuizAttemptRepository.class);final QuizAttemptService service=new QuizAttemptService(quizzes,mock(QuizQuestionRepository.class),attempts,mock(EnrollmentRepository.class),mock(UserRepository.class),mock(QuizService.class),new AutoGradingService(),mock(QuizAttemptAnswerRepository.class));
    @Test void unauthenticatedStudentCannotRetrieveQuizSettings(){assertThrows(InvalidCredentialsException.class,()->service.getStudentQuizSettings(null,81));verifyNoInteractions(quizzes,attempts);}

}
