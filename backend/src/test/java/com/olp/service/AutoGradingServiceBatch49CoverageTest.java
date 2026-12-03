package com.olp.service;

import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.exception.*;
import com.olp.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.context.ApplicationEventPublisher;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class AutoGradingServiceBatch49CoverageTest {
    private final AutoGradingService service = new AutoGradingService();
    private Question question(QuestionType type, String answer) {
        Question q = mock(Question.class);
        when(q.getQuestionType()).thenReturn(type);
        when(q.getCorrectAnswer()).thenReturn(answer);
        return q;
    }
    @Test void nullQuestionsAreInvalid() {
        assertEquals(EvaluationStatus.INVALID_SUBMISSION, service.evaluateQuestion(null, "A").getStatus());
        assertEquals(EvaluationStatus.INVALID_SUBMISSION, service.evaluateQuizQuestion(null, "A").getStatus());
        assertEquals(EvaluationStatus.INVALID_SUBMISSION, service.evaluateQuizQuestion(mock(QuizQuestion.class), "A").getStatus());
    }
    @Test void missingMarksUseDefaultsAndShortAnswerIgnoresCase() {
        QuizQuestion qq = mock(QuizQuestion.class);
        Question q = question(QuestionType.SHORT_ANSWER, " Java ");
        when(qq.getQuestion()).thenReturn(q);
        var result = service.evaluateQuizQuestion(qq, "java");
        assertEquals(EvaluationStatus.CORRECT, result.getStatus());
        assertEquals(0, BigDecimal.ONE.compareTo(result.getAwardedMarks()));
    }
    @Test void shortAnswersRejectWrongAndMissingExpectedAnswers() {
        assertEquals(EvaluationStatus.INCORRECT, service.evaluateQuestion(question(QuestionType.SHORT_ANSWER, "Java"), "Python").getStatus());
        assertEquals(EvaluationStatus.INVALID_SUBMISSION, service.evaluateQuestion(question(QuestionType.SHORT_ANSWER, " "), "Java").getStatus());
    }
    @Test void missingTypeAndInvalidNumericalConfigurationAreInvalid() {
        assertEquals(EvaluationStatus.INVALID_SUBMISSION, service.evaluateQuestion(question(null, "A"), "A").getStatus());
        assertEquals(EvaluationStatus.INVALID_SUBMISSION, service.evaluateQuestion(question(QuestionType.NUMERICAL, "abc"), "1").getStatus());
    }
    @Test void multipleSelectWithMissingOrEmptyOptions() {
        assertEquals(EvaluationStatus.INVALID_SUBMISSION, service.evaluateQuestion(question(QuestionType.MULTIPLE_SELECT, null), "A").getStatus());
        assertEquals(EvaluationStatus.UNANSWERED, service.evaluateQuestion(question(QuestionType.MULTIPLE_SELECT, "A"), "[]").getStatus());
        assertEquals(EvaluationStatus.CORRECT, service.evaluateQuestion(question(QuestionType.MULTIPLE_SELECT, "A"), "a").getStatus());
    }
    @Test void quizSummaryCountsUnansweredAndInvalid() {
        Question a = question(QuestionType.MULTIPLE_CHOICE, "A");
        Question b = question(null, "B");
        when(a.getId()).thenReturn(1); when(b.getId()).thenReturn(2);
        QuizQuestion qa = mock(QuizQuestion.class), qb = mock(QuizQuestion.class);
        when(qa.getQuestion()).thenReturn(a); when(qb.getQuestion()).thenReturn(b);
        var result = service.evaluateQuizSubmission(null, List.of(qa,qb), null, null);
        assertEquals(1, result.getUnansweredCount());
        assertEquals(1, result.getIncorrectCount());
    }

}
