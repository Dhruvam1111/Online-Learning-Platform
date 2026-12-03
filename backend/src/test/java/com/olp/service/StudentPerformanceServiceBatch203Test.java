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
class StudentPerformanceServiceBatch203Test {

    @Test void topicsExcludePublishedAssessmentsFromOtherCourses(){var read=mock(StudentPerformanceReadRepository.class);var quizAnswers=mock(QuizAttemptAnswerRepository.class);var examAnswers=mock(ExamAttemptAnswerRepository.class);var s=new StudentPerformanceService(read,mock(UserRepository.class),mock(CourseProgressService.class),quizAnswers,examAnswers,mock(ExamQuestionRepository.class));User u=new User();u.setId(202);u.setRole("student");Course c=new Course();c.setId(204);Quiz q=new Quiz();q.setCourse(c);q.setResultsPublished(true);q.setResultsWithheld(false);QuizAttempt qa=new QuizAttempt();qa.setQuiz(q);qa.setObtainedMarks(java.math.BigDecimal.ONE);qa.setSubmittedAt(LocalDateTime.of(2026,1,1,1,0));qa.setIsPublished(true);Exam e=new Exam();e.setCourse(c);e.setResultsPublished(true);e.setResultsWithheld(false);ExamAttempt ea=new ExamAttempt();ea.setExam(e);ea.setObtainedMarks(java.math.BigDecimal.ONE);ea.setSubmittedAt(LocalDateTime.of(2026,1,1,1,0));ea.setIsPublished(true);when(read.existsByStudentIdAndCourseId(202,203)).thenReturn(true);when(read.quizzes(202)).thenReturn(List.of(qa));when(read.exams(202)).thenReturn(List.of(ea));assertTrue(s.topics(u,203).isEmpty());verifyNoInteractions(quizAnswers,examAnswers);}

}
