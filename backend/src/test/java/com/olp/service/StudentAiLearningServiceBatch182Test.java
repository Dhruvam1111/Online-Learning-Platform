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
class StudentAiLearningServiceBatch182Test {

    final CourseRepository courses=mock(CourseRepository.class);final QuestionRepository questions=mock(QuestionRepository.class);final QuizAttemptAnswerRepository answers=mock(QuizAttemptAnswerRepository.class);final ExamAttemptRepository attempts=mock(ExamAttemptRepository.class);
    final StudentAiLearningService service=new StudentAiLearningService(courses,mock(EnrollmentRepository.class),mock(LectureRepository.class),mock(LectureMaterialRepository.class),questions,answers,attempts,mock(AiLearningQueryRepository.class),mock(LlmOrchestrationService.class),mock(LessonRepository.class),null,mock(AiLectureSynthesisRepository.class));
    User student(){User u=new User();u.setId(81);u.setRole("student");return u;}
    @Test void unauthenticatedStudentCannotAccessAiAnalysis(){assertThrows(InvalidCredentialsException.class,()->service.getQuestionExplanation(null,82,null));assertThrows(InvalidCredentialsException.class,()->service.identifyWeakTopics(null,82));assertThrows(InvalidCredentialsException.class,()->service.recommendLearningResources(null,82));verifyNoInteractions(courses,questions,answers,attempts);}
    @Test void examAttemptWithoutOwnerCannotExposeQuestion(){Question q=new Question();q.setId(82);when(questions.findByIdWithDetails(82)).thenReturn(Optional.of(q));when(attempts.findById(83)).thenReturn(Optional.of(new ExamAttempt()));assertEquals("Access denied to attempt questions",assertThrows(org.springframework.security.access.AccessDeniedException.class,()->service.getQuestionExplanation(student(),82,83)).getMessage());}
    @Test void anotherStudentAttemptCannotExposeQuestion(){Question q=new Question();q.setId(82);when(questions.findByIdWithDetails(82)).thenReturn(Optional.of(q));ExamAttempt a=new ExamAttempt();User other=new User();other.setId(99);a.setStudent(other);when(attempts.findById(83)).thenReturn(Optional.of(a));assertThrows(org.springframework.security.access.AccessDeniedException.class,()->service.getQuestionExplanation(student(),82,83));}
    @Test void positiveMarksYieldStrongTopicFeedback(){Course c=new Course();c.setId(82);c.setTitle("Networks");when(courses.findById(82)).thenReturn(Optional.of(c));Question q=new Question();q.setTopic("Routing");QuizAttemptAnswer a=new QuizAttemptAnswer();a.setQuestion(q);a.setAwardedMarks(java.math.BigDecimal.ONE);when(answers.findStudentAnswersByCourse(81,82)).thenReturn(List.of(a));var result=service.identifyWeakTopics(student(),82);assertEquals(100.0,result.getOverallAccuracy(),0.001);assertTrue(result.getWeakTopics().isEmpty());assertTrue(result.getFeedbackSummary().contains("strong competency"));}

}
