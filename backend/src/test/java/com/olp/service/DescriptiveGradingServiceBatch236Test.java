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
class DescriptiveGradingServiceBatch236Test {

    @Test void missingAwardedMarksDoNotInflatePublishedScore(){QuizAttemptAnswerRepository answers=mock(QuizAttemptAnswerRepository.class);QuizAttemptRepository attempts=mock(QuizAttemptRepository.class);var s=new DescriptiveGradingService(answers,attempts,null,null,null,null);QuizAttempt a=new QuizAttempt();a.setId(236);a.setIsPublished(false);QuizAttemptAnswer unscored=mock(QuizAttemptAnswer.class);when(unscored.getEvaluationStatus()).thenReturn(EvaluationStatus.PARTIALLY_CORRECT);QuizAttemptAnswer scored=mock(QuizAttemptAnswer.class);when(scored.getEvaluationStatus()).thenReturn(EvaluationStatus.PUBLISHED);when(scored.getAwardedMarks()).thenReturn(java.math.BigDecimal.TEN);when(answers.findByAttemptId(236)).thenReturn(List.of(unscored,scored));s.recalculateAttemptScore(a);assertEquals(java.math.BigDecimal.TEN,a.getObtainedMarks());assertTrue(a.getIsPublished());verify(attempts).save(a);}

}
