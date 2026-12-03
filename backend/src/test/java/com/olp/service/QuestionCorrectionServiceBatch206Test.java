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
class QuestionCorrectionServiceBatch206Test {

    final ReportedQuestionRepository reports=mock(ReportedQuestionRepository.class);final QuestionRepository questions=mock(QuestionRepository.class);final ExamRepository exams=mock(ExamRepository.class);final QuizRepository quizzes=mock(QuizRepository.class);final ExamQuestionRepository eqs=mock(ExamQuestionRepository.class);final QuizQuestionRepository qqs=mock(QuizQuestionRepository.class);final ExamAttemptRepository eas=mock(ExamAttemptRepository.class);final QuizAttemptRepository qas=mock(QuizAttemptRepository.class);final ApplicationEventPublisher publisher=mock(ApplicationEventPublisher.class);
    final QuestionCorrectionService s=new QuestionCorrectionService(reports,questions,exams,quizzes,eqs,qqs,eas,qas,mock(QuizAttemptAnswerRepository.class),mock(CourseRepository.class),mock(CourseInstructorRepository.class),mock(UserRepository.class),mock(ResultVersionRepository.class),null,publisher);
    final User admin=new User();final Course course=new Course();final Question q=new Question();
    ReportedQuestion setup(AssessmentType type){admin.setId(206);admin.setRole("admin");course.setId(207);q.setId(208);q.setDefaultMarks(java.math.BigDecimal.ONE);ReportedQuestion r=new ReportedQuestion(type,209,208,course);r.setId(210);r.setCorrectionApplied(false);when(reports.findById(210)).thenReturn(Optional.of(r));when(questions.findById(208)).thenReturn(Optional.of(q));return r;}
    @Test void examCorrectionIgnoresActiveAttempt(){var r=setup(AssessmentType.EXAM);Exam exam=new Exam();exam.setId(209);exam.setTitle("Exam");when(exams.findById(209)).thenReturn(Optional.of(exam));ExamQuestion link=new ExamQuestion();link.setMarks(java.math.BigDecimal.TEN);when(eqs.findByExamIdAndQuestionId(209,208)).thenReturn(Optional.of(link));ExamAttempt a=new ExamAttempt();a.setStatus("IN_PROGRESS");when(eas.findByExamId(209)).thenReturn(List.of(a));var result=s.applyCorrection(admin,210,new ApplyQuestionCorrectionRequest(QuestionCorrectionPolicy.AWARD_FULL_MARKS,"Correct question"));assertEquals(0,result.getAffectedAttemptsCount());assertTrue(r.getCorrectionApplied());verify(eas,never()).save(any());verify(reports).save(r);}
    @Test void quizCorrectionUsesExplicitPolicyAndSkipsActiveAttempt(){var r=setup(AssessmentType.QUIZ);Quiz quiz=new Quiz();quiz.setId(209);quiz.setTitle("Quiz");when(quizzes.findById(209)).thenReturn(Optional.of(quiz));QuizQuestion link=new QuizQuestion();link.setMarks(java.math.BigDecimal.TEN);when(qqs.findByQuizIdAndQuestionId(209,208)).thenReturn(Optional.of(link));QuizAttempt a=new QuizAttempt();a.setStatus(QuizAttemptStatus.IN_PROGRESS);when(qas.findByQuizId(209)).thenReturn(List.of(a));var result=s.applyCorrection(admin,210,new ApplyQuestionCorrectionRequest(QuestionCorrectionPolicy.DROP_AND_RESCALE,"Invalid question"));assertEquals(QuestionCorrectionPolicy.DROP_AND_RESCALE,result.getPolicy());assertEquals(0,result.getAffectedAttemptsCount());assertTrue(r.getCorrectionApplied());verify(qas,never()).save(any());}
    @Test void assignmentCorrectionIsNotSupported(){var r=setup(AssessmentType.ASSIGNMENT);assertEquals("Unsupported assessment type: ASSIGNMENT",assertThrows(IllegalArgumentException.class,()->s.applyCorrection(admin,210,null)).getMessage());verify(reports,never()).save(any());assertFalse(r.getCorrectionApplied());}

}
