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
class InstructorMissedTopicsServiceBatch226Test {

    @Test void analyticsDerivesCorrectnessAndFallbackMarksForPublishedAnswers(){CourseRepository courses=mock(CourseRepository.class);QuizAttemptAnswerRepository quizzes=mock(QuizAttemptAnswerRepository.class);ExamAttemptAnswerRepository exams=mock(ExamAttemptAnswerRepository.class);var service=new InstructorMissedTopicsService(courses,mock(CourseInstructorRepository.class),quizzes,exams,mock(ReportedQuestionRepository.class),mock(UserRepository.class));User admin=new User();admin.setId(1);admin.setRole("admin");Course c=new Course();c.setId(226);c.setTitle("Networks");when(courses.findById(226)).thenReturn(Optional.of(c));Question q=new Question();q.setId(227);q.setQuestionText("Routing");q.setDefaultMarks(java.math.BigDecimal.ZERO);QuizAttemptAnswer correct=new QuizAttemptAnswer();correct.setQuestion(q);correct.setMaxMarks(java.math.BigDecimal.TEN);correct.setAwardedMarks(java.math.BigDecimal.TEN);correct.setEvaluationStatus(EvaluationStatus.PUBLISHED);QuizAttemptAnswer wrong=new QuizAttemptAnswer();wrong.setQuestion(q);wrong.setMaxMarks(java.math.BigDecimal.ZERO);wrong.setAwardedMarks(java.math.BigDecimal.ZERO);wrong.setSubmittedAnswer("Wrong");wrong.setEvaluationStatus(EvaluationStatus.PUBLISHED);ExamAttemptAnswer pending=new ExamAttemptAnswer(null,q,"Awaiting grading",LocalDateTime.now());pending.setMarksAwarded(null);when(quizzes.findSubmittedAnswersForAnalytics(226,null,false,null,null)).thenReturn(List.of(correct,wrong));when(exams.findSubmittedAnswersForAnalytics(226,null,false,null,null)).thenReturn(List.of(pending));var result=service.getMissedQuestions(admin,226,5,"ALL",null,null,null,false,false,30.0,1);assertEquals(1,result.size());assertEquals(2L,result.get(0).getTotalAttempts());assertEquals(1L,result.get(0).getCorrectCount());assertEquals(1L,result.get(0).getIncorrectCount());assertEquals(1L,result.get(0).getPendingGradingCount());}

}
