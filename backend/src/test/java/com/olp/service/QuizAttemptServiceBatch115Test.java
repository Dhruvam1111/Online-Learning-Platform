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
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class QuizAttemptServiceBatch115Test {

    final QuizAttemptRepository attempts=mock(QuizAttemptRepository.class);
    final UserRepository users=mock(UserRepository.class);
    final QuizAttemptService service=new QuizAttemptService(mock(QuizRepository.class),mock(QuizQuestionRepository.class),attempts,mock(EnrollmentRepository.class),users,mock(QuizService.class));
    User student(){User user=new User();user.setId(7);user.setRole("student");user.setAccountStatus("active");return user;}
    @Test void resolveUserUsesAuthenticatedEntity(){Authentication auth=mock(Authentication.class);User user=student();when(auth.getPrincipal()).thenReturn(user);assertSame(user,service.resolveUser(auth));verifyNoInteractions(users);}
    @Test void missingAttemptCannotBeEvaluated(){when(attempts.findByIdAndQuizId(9,8)).thenReturn(Optional.empty());assertEquals("Quiz attempt not found with id: 9 for quiz: 8",assertThrows(ResourceNotFoundException.class,()->service.getAttemptEvaluation(student(),8,9)).getMessage());verify(attempts,never()).save(any());}
    @Test void missingAttemptCannotBeRead(){when(attempts.findByIdAndQuizId(10,8)).thenReturn(Optional.empty());assertEquals("Quiz attempt not found with id: 10 for quiz: 8",assertThrows(ResourceNotFoundException.class,()->service.getQuizAttemptStatus(student(),8,10)).getMessage());verify(attempts,never()).save(any());}

}
