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
class StudentPerformanceServiceBatch178Test {

    final StudentPerformanceReadRepository read=mock(StudentPerformanceReadRepository.class);
    final StudentPerformanceService service=new StudentPerformanceService(read,mock(UserRepository.class),mock(CourseProgressService.class),mock(QuizAttemptAnswerRepository.class),mock(ExamAttemptAnswerRepository.class),mock(ExamQuestionRepository.class));
    User student(){User u=new User();u.setId(71);u.setRole("student");return u;}
    QuizAttempt quiz(int courseId){Course c=new Course();c.setId(courseId);Quiz q=new Quiz();q.setId(73);q.setCourse(c);q.setTotalMarks(java.math.BigDecimal.TEN);q.setResultsPublished(true);q.setResultsWithheld(false);QuizAttempt a=new QuizAttempt();a.setId(74);a.setQuiz(q);a.setObtainedMarks(java.math.BigDecimal.ONE);a.setSubmittedAt(LocalDateTime.of(2026,1,1,12,0));a.setIsPublished(true);return a;}
    @Test void quizWithoutMarksOrSubmissionTimeDoesNotAppearInHistory(){QuizAttempt a=quiz(72);a.setObtainedMarks(null);QuizAttempt b=quiz(72);b.setSubmittedAt(null);when(read.quizzes(71)).thenReturn(List.of(a,b));assertTrue(service.history(student(),null).isEmpty());}
    @Test void publishedQuizFromAnotherCourseIsFilteredOut(){when(read.existsByStudentIdAndCourseId(71,72)).thenReturn(true);when(read.quizzes(71)).thenReturn(List.of(quiz(72),quiz(75)));var rows=service.history(student(),72);assertEquals(1,rows.size());assertEquals(72,rows.get(0).courseId());assertEquals(10.0,rows.get(0).percentage(),0.0001);}
    @Test void withheldQuizIsNotVisibleEvenIfAttemptPublished(){QuizAttempt a=quiz(72);a.getQuiz().setResultsWithheld(true);when(read.quizzes(71)).thenReturn(List.of(a));assertTrue(service.history(student(),null).isEmpty());}

}
