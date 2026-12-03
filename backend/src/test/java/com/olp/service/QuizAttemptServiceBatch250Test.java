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
class QuizAttemptServiceBatch250Test {

    @Test void adminEvaluationClassifiesPublishedAnswersIncludingLegacyMissingMarks(){
        var attempts=mock(QuizAttemptRepository.class);var answers=mock(QuizAttemptAnswerRepository.class);
        var service=new QuizAttemptService(null,null,attempts,null,null,null,null,answers);
        User admin=new User();admin.setId(250);admin.setRole("admin");Quiz quiz=new Quiz();quiz.setId(251);quiz.setTotalMarks(java.math.BigDecimal.TEN);
        QuizAttempt attempt=new QuizAttempt();attempt.setId(252);attempt.setQuiz(quiz);
        when(attempts.findByIdAndQuizId(252,251)).thenReturn(Optional.of(attempt));
        List<QuizAttemptAnswer> rows=new ArrayList<>();
        java.math.BigDecimal[] marks={java.math.BigDecimal.TEN,java.math.BigDecimal.ONE,java.math.BigDecimal.ZERO,null};
        for(int i=0;i<marks.length;i++){Question q=new Question();q.setId(i+1);q.setQuestionType(QuestionType.NUMERICAL);QuizAttemptAnswer row=mock(QuizAttemptAnswer.class);when(row.getQuestion()).thenReturn(q);when(row.getEvaluationStatus()).thenReturn(EvaluationStatus.PUBLISHED);when(row.getAwardedMarks()).thenReturn(marks[i]);when(row.getMaxMarks()).thenReturn(java.math.BigDecimal.TEN);rows.add(row);}
        when(answers.findByAttemptId(252)).thenReturn(rows);
        var summary=service.getAttemptEvaluation(admin,251,252);assertEquals(1,summary.getCorrectCount());assertEquals(1,summary.getPartiallyCorrectCount());assertEquals(2,summary.getIncorrectCount());assertEquals(4,summary.getResults().size());
    }

}
