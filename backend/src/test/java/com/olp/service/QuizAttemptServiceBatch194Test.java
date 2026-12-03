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
class QuizAttemptServiceBatch194Test {

    final QuizAttemptRepository attempts=mock(QuizAttemptRepository.class); final QuizAttemptAnswerRepository answers=mock(QuizAttemptAnswerRepository.class);
    final QuizAttemptService service=new QuizAttemptService(mock(QuizRepository.class),mock(QuizQuestionRepository.class),attempts,mock(EnrollmentRepository.class),mock(UserRepository.class),mock(QuizService.class),new AutoGradingService(),answers);
    final User student=new User(), admin=new User(), grader=new User(); final Quiz quiz=new Quiz(); final QuizAttempt attempt=new QuizAttempt();
    java.math.BigDecimal marks(int n){return java.math.BigDecimal.valueOf(n);}
    void setup(){student.setId(194);student.setRole("student");admin.setId(195);admin.setRole("admin");grader.setId(196);grader.setName("Grader");quiz.setId(197);quiz.setTotalMarks(marks(20));quiz.setPassingMarks(marks(10));quiz.setShowCorrectAnswers(true);quiz.setShowFeedback(true);quiz.setFeedbackReleased(true);quiz.setAnswerReleaseTiming("IMMEDIATELY");quiz.setResultsWithheld(false);attempt.setId(198);attempt.setQuiz(quiz);attempt.setStudent(student);attempt.setObtainedMarks(marks(12));attempt.setIsPublished(true);attempt.setOverallFeedback("Good work");attempt.setGrader(grader);when(attempts.findByIdAndQuizId(198,197)).thenReturn(Optional.of(attempt));}
    QuizAttemptAnswer answer(int id,EvaluationStatus status,Integer awarded,Integer maximum){Question q=new Question();q.setId(id);q.setQuestionType(QuestionType.MULTIPLE_CHOICE);q.setCorrectAnswer("A");QuizAttemptAnswer a=new QuizAttemptAnswer();a.setQuestion(q);a.setEvaluationStatus(status);a.setAwardedMarks(awarded==null?null:marks(awarded));a.setMaxMarks(maximum==null?null:marks(maximum));a.setSubmittedAnswer("B");a.setFeedback("Explanation");return a;}
    @Test void allEvaluationStatusesAndPublishedMarkBoundariesAreCounted(){setup();when(answers.findByAttemptId(198)).thenReturn(List.of(answer(1,EvaluationStatus.CORRECT,2,2),answer(2,EvaluationStatus.INCORRECT,0,2),answer(3,EvaluationStatus.PARTIALLY_CORRECT,1,2),answer(4,EvaluationStatus.MANUAL_GRADING_REQUIRED,0,2),answer(5,EvaluationStatus.EVALUATED_UNPUBLISHED,1,2),answer(6,EvaluationStatus.PUBLISHED,2,2),answer(7,EvaluationStatus.PUBLISHED,1,2),answer(8,EvaluationStatus.PUBLISHED,0,2),answer(9,EvaluationStatus.PUBLISHED,null,2),answer(10,EvaluationStatus.UNANSWERED,0,2),answer(11,EvaluationStatus.INVALID_SUBMISSION,0,2),answer(12,null,0,2)));var result=service.getAttemptEvaluation(admin,197,198);assertEquals(2,result.getCorrectCount());assertEquals(4,result.getIncorrectCount());assertEquals(2,result.getPartiallyCorrectCount());assertEquals(2,result.getManualGradingCount());assertEquals(1,result.getUnansweredCount());assertEquals(12,result.getResults().size());assertEquals(Integer.valueOf(196),result.getGraderId());assertEquals("Grader",result.getGraderName());assertTrue(result.getPassed());}
    @Test void publishedStudentFeedbackIncludesGraderButPendingMarksAreHidden(){setup();when(answers.findByAttemptId(198)).thenReturn(List.of(answer(1,EvaluationStatus.EVALUATED_UNPUBLISHED,2,2),answer(2,EvaluationStatus.MANUAL_GRADING_REQUIRED,0,2),answer(3,EvaluationStatus.CORRECT,2,2)));var result=service.getAttemptEvaluation(student,197,198);assertEquals("Good work",result.getOverallFeedback());assertEquals(Integer.valueOf(196),result.getGraderId());assertEquals(EvaluationStatus.MANUAL_GRADING_REQUIRED,result.getResults().get(0).getStatus());assertEquals(java.math.BigDecimal.ZERO,result.getResults().get(0).getAwardedMarks());assertNull(result.getResults().get(1).getFeedback());assertEquals("Explanation",result.getResults().get(2).getFeedback());assertTrue(result.getPassed());}
    @Test void disabledQuizFeedbackRedactsIndividualAndOverallFeedback(){setup();quiz.setShowFeedback(false);when(answers.findByAttemptId(198)).thenReturn(List.of(answer(1,EvaluationStatus.CORRECT,2,2)));var result=service.getAttemptEvaluation(student,197,198);assertNull(result.getOverallFeedback());assertNull(result.getGraderId());assertNull(result.getResults().get(0).getFeedback());assertEquals("A",result.getResults().get(0).getCorrectAnswer());}
    @Test void passingThresholdAndWithheldResultsAreDistinct(){setup();attempt.setObtainedMarks(marks(9));assertFalse(service.getAttemptEvaluation(student,197,198).getPassed());quiz.setResultsWithheld(true);when(answers.findByAttemptId(198)).thenReturn(List.of(answer(1,EvaluationStatus.CORRECT,2,2)));var result=service.getAttemptEvaluation(student,197,198);assertNull(result.getPassed());assertNull(result.getTotalAwardedMarks());assertNull(result.getResults().get(0).getCorrectAnswer());assertEquals(java.math.BigDecimal.ZERO,result.getResults().get(0).getAwardedMarks());}

}
