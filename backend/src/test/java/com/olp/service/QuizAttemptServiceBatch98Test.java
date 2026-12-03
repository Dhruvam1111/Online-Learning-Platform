package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.service.*;
import com.olp.exception.*;
import com.olp.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.context.ApplicationEventPublisher;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class QuizAttemptServiceBatch98Test {

    final QuizAttemptRepository attempts=mock(QuizAttemptRepository.class);
    final QuizAttemptService service=new QuizAttemptService(mock(QuizRepository.class),mock(QuizQuestionRepository.class),attempts,mock(EnrollmentRepository.class),mock(UserRepository.class),mock(QuizService.class));
    final LocalDateTime now=LocalDateTime.of(2030,1,1,12,0);
    User student(int id){User u=new User();u.setId(id);u.setRole("student");u.setAccountStatus("active");return u;}
    @Test void unpublishedQuizCannotBeAttempted(){Quiz q=new Quiz();q.setStatus(QuizStatus.DRAFT);assertThrows(IllegalStateException.class,()->service.validateAvailabilityWindow(q,now));}
    @Test void timerExpiresEvenWithoutPersistedExpiry(){Quiz q=new Quiz();q.setTimeLimitMinutes(10);QuizAttempt a=new QuizAttempt();a.setStartedAt(now.minusMinutes(11));a.setExpiresAt(null);assertTrue(service.isAttemptExpired(q,a,now));a.setStartedAt(now.minusMinutes(10));q.setAvailableUntil(null);assertFalse(service.isAttemptExpired(q,a,now));}
    @Test void attemptOwnerMustMatch(){QuizAttempt a=new QuizAttempt();a.setStudent(student(5));when(attempts.findByIdAndQuizId(7,3)).thenReturn(Optional.of(a));User u=student(6);assertThrows(AccessDeniedException.class,()->service.getQuizAttemptStatus(u,3,7));}
    @Test void missingAttemptIdsRejected(){User u=student(6);assertThrows(IllegalArgumentException.class,()->service.getQuizAttemptStatus(u,null,7));assertThrows(IllegalArgumentException.class,()->service.getQuizAttemptStatus(u,3,null));}
    @Test void evaluationRejectsMissingIdentityOrIds(){assertThrows(InvalidCredentialsException.class,()->service.getAttemptEvaluation(null,3,7));assertThrows(IllegalArgumentException.class,()->service.getAttemptEvaluation(student(6),null,7));assertThrows(IllegalArgumentException.class,()->service.getAttemptEvaluation(student(6),3,null));}
    @Test void noQuizIdForSettingsRejected(){assertThrows(IllegalArgumentException.class,()->service.getStudentQuizSettings(student(6),null));}

}
