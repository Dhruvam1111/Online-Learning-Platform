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
class AutoGradingServiceBatch156Test {

    final AutoGradingService service=new AutoGradingService();
    Question question(QuestionType type,String answer){Question q=new Question();q.setId(9);q.setQuestionType(type);q.setCorrectAnswer(answer);q.setDefaultMarks(java.math.BigDecimal.TEN);return q;}
    @Test void missingMultipleChoiceKeyIsInvalid(){var r=service.evaluateQuestion(question(QuestionType.MULTIPLE_CHOICE,"  "),"A");assertEquals(EvaluationStatus.INVALID_SUBMISSION,r.getStatus());assertEquals(java.math.BigDecimal.ZERO,r.getAwardedMarks());assertEquals("Question has no configured correct answer",r.getFeedback());}
    @Test void invalidTrueFalseKeyIsInvalidEvenForValidStudentAnswer(){var r=service.evaluateQuestion(question(QuestionType.TRUE_FALSE,"maybe"),"true");assertEquals(EvaluationStatus.INVALID_SUBMISSION,r.getStatus());assertEquals("Configured answer is not a valid boolean",r.getFeedback());}
    @Test void nullQuestionTypeCannotBeGraded(){Question q=mock(Question.class);when(q.getDefaultMarks()).thenReturn(java.math.BigDecimal.TEN);var r=service.evaluateQuestion(q,"A");assertEquals(EvaluationStatus.INVALID_SUBMISSION,r.getStatus());assertEquals("Question type is null",r.getFeedback());}

}
