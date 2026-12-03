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
class AutoGradingServiceBatch167Test {

    final AutoGradingService service=new AutoGradingService();
    @Test void selectedOptionsAreSerializedAndGradedWithoutAnswerText(){Question q=new Question();q.setId(1);q.setQuestionType(QuestionType.MULTIPLE_SELECT);q.setCorrectAnswer("[\"A\",\"B\"]");QuizQuestion link=new QuizQuestion();link.setQuestion(q);link.setMarks(java.math.BigDecimal.TEN);var summary=service.evaluateQuizSubmission(new Quiz(),List.of(link),List.of(new QuestionAnswerSubmission(1,List.of("b","a"))),null);assertEquals(1,summary.getCorrectCount());assertEquals(0,java.math.BigDecimal.TEN.compareTo(summary.getTotalAwardedMarks()));}
    @Test void malformedJsonFallsBackToCommaSeparatedOptions(){Question q=new Question();q.setId(1);q.setQuestionType(QuestionType.MULTIPLE_SELECT);q.setCorrectAnswer("[A,B]");q.setDefaultMarks(java.math.BigDecimal.ONE);assertEquals(EvaluationStatus.CORRECT,service.evaluateQuestion(q,"[A,B]").getStatus());}

}
