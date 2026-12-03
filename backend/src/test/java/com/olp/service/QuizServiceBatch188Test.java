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
class QuizServiceBatch188Test {

    final QuizRepository quizzes=mock(QuizRepository.class);final QuizQuestionRepository links=mock(QuizQuestionRepository.class);final CourseRepository courses=mock(CourseRepository.class);final QuestionRepository questions=mock(QuestionRepository.class);
    final QuizService service=new QuizService(quizzes,questions,links,courses,mock(CourseModuleRepository.class),mock(LessonRepository.class),mock(CourseInstructorRepository.class),mock(UserRepository.class));
    final User admin=new User();
    QuizRequest request(){admin.setId(188);admin.setRole("admin");admin.setAccountStatus("active");Course c=new Course();c.setId(189);when(courses.findById(189)).thenReturn(Optional.of(c));when(quizzes.save(any(Quiz.class))).thenAnswer(i->{Quiz q=i.getArgument(0);q.setId(190);return q;});when(questions.save(any(Question.class))).thenAnswer(i->{Question q=i.getArgument(0);q.setId(191);return q;});when(links.save(any(QuizQuestion.class))).thenAnswer(i->i.getArgument(0));QuizRequest r=new QuizRequest();r.setCourseId(189);r.setTitle("Quiz");return r;}
    @Test void publishedQuizWithoutLinkedQuestionsRejectsPositiveTotal(){var r=request();r.setStatus("PUBLISHED");r.setTotalMarks(java.math.BigDecimal.TEN);assertTrue(assertThrows(IllegalArgumentException.class,()->service.createQuiz(admin,r)).getMessage().contains("sum of linked question marks (0)"));}
    @Test void linkedQuestionTotalMustMatchExplicitTotal(){var r=request();var q=new QuizQuestionRequest();q.setQuestionText("Explain TCP");q.setQuestionType("DESCRIPTIVE");q.setMarks(java.math.BigDecimal.ONE);q.setOrderIndex(1);r.setQuestions(List.of(q));r.setTotalMarks(java.math.BigDecimal.TEN);assertTrue(assertThrows(IllegalArgumentException.class,()->service.createQuiz(admin,r)).getMessage().contains("must equal the sum of linked question marks"));}
    @Test void explicitQuestionOverridesAndFeedbackArePersisted(){var r=request();r.setFeedbackReleased(true);r.setIsExam(true);r.setShowCorrectAnswers(true);r.setShowFeedback(true);r.setAnswerReleaseTiming("NEVER");var q=new QuizQuestionRequest();q.setQuestionText("Explain TCP");q.setQuestionType("DESCRIPTIVE");q.setMarks(java.math.BigDecimal.TEN);q.setNegativeMarks(java.math.BigDecimal.ONE);q.setNumericalTolerance(java.math.BigDecimal.ZERO);q.setRequiresManualGrading(false);q.setOrderIndex(2);q.setIsRequired(false);r.setQuestions(List.of(q));var result=service.createQuiz(admin,r);assertEquals(java.math.BigDecimal.TEN,result.getTotalMarks());assertTrue(result.getFeedbackReleased());assertEquals("NEVER",result.getAnswerReleaseTiming());ArgumentCaptor<Question> cap=ArgumentCaptor.forClass(Question.class);verify(questions).save(cap.capture());assertEquals(Boolean.FALSE,cap.getValue().getRequiresManualGrading());}
    @Test void nullQuestionEntryRejected(){var r=request();r.setQuestions(Arrays.asList((QuizQuestionRequest)null));assertEquals("Question item cannot be null",assertThrows(IllegalArgumentException.class,()->service.createQuiz(admin,r)).getMessage());verifyNoInteractions(links);}
    @Test void blankNewQuestionTextRejected(){var r=request();var q=new QuizQuestionRequest();q.setQuestionText("  ");r.setQuestions(List.of(q));assertEquals("Question text is required when creating a new question",assertThrows(IllegalArgumentException.class,()->service.createQuiz(admin,r)).getMessage());verify(questions,never()).save(any());}
    @Test void invalidOrderIndexRejected(){var r=request();var q=new QuizQuestionRequest();q.setQuestionText("Question");q.setOrderIndex(0);r.setQuestions(List.of(q));assertEquals("Order index must be at least 1",assertThrows(IllegalArgumentException.class,()->service.createQuiz(admin,r)).getMessage());verify(links,never()).save(any());}
    @Test void zeroTimeLimitRejected(){var r=request();r.setTimeLimitMinutes(0);assertEquals("Time limit must be at least 1 minute",assertThrows(IllegalArgumentException.class,()->service.createQuiz(admin,r)).getMessage());verify(quizzes,never()).save(any());}

}
