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
class DescriptiveGradingServiceBatch166Test {

    final QuizAttemptAnswerRepository answers=mock(QuizAttemptAnswerRepository.class);
    final QuizAttemptRepository attempts=mock(QuizAttemptRepository.class);
    final QuizRepository quizzes=mock(QuizRepository.class);
    final CourseRepository courses=mock(CourseRepository.class);
    final DescriptiveGradingService service=new DescriptiveGradingService(answers,attempts,quizzes,courses,mock(CourseInstructorRepository.class),mock(UserRepository.class));
    final User admin=new User(); final QuizAttempt attempt=new QuizAttempt(); final QuizAttemptAnswer answer=new QuizAttemptAnswer(); final Course course=new Course(); final Quiz quiz=new Quiz();
    void setup(){admin.setId(1);admin.setRole("admin");admin.setAccountStatus("active");course.setId(2);quiz.setId(3);quiz.setCourse(course);attempt.setId(4);attempt.setQuiz(quiz);User student=new User();student.setId(5);attempt.setStudent(student);attempt.setIsPublished(false);answer.setAttempt(attempt);answer.setEvaluationStatus(EvaluationStatus.EVALUATED_UNPUBLISHED);answer.setAwardedMarks(java.math.BigDecimal.TEN);when(answers.findByIdWithDetails(6)).thenReturn(Optional.of(answer));when(attempts.findById(4)).thenReturn(Optional.of(attempt));when(answers.save(answer)).thenReturn(answer);when(attempts.save(attempt)).thenReturn(attempt);}
    @Test void publishAnswerFeedbackSetsEvaluationTimeAndRecalculates(){setup();when(answers.findByAttemptId(4)).thenReturn(List.of(answer));var result=service.addOrUpdateAnswerFeedback(admin,6,new AnswerFeedbackRequest("Good reasoning",true));assertEquals("Good reasoning",result.getFeedback());assertNotNull(answer.getEvaluatedAt());assertEquals(EvaluationStatus.PUBLISHED,answer.getEvaluationStatus());assertEquals(java.math.BigDecimal.TEN,attempt.getObtainedMarks());assertTrue(attempt.getIsPublished());verify(attempts).save(attempt);}
    @Test void publishOverallFeedbackAndRetrieveAsAdmin(){setup();service.addOrUpdateSubmissionFeedback(admin,4,new SubmissionFeedbackRequest("Well done",true));assertTrue(attempt.getIsPublished());assertEquals("Well done",service.getSubmissionFeedback(admin,4).getOverallFeedback());verify(attempts).save(attempt);}
    @Test void queueWithQuizOutsideSelectedCourseIsDenied(){setup();when(courses.findById(2)).thenReturn(Optional.of(course));Course other=new Course();other.setId(99);quiz.setCourse(other);when(quizzes.findByIdWithDetails(3)).thenReturn(Optional.of(quiz));assertThrows(org.springframework.security.access.AccessDeniedException.class,()->service.getGradingQueue(admin,2,3,null));verify(answers,never()).findDescriptiveGradingQueue(anySet(),any(),any(),any());}

}
