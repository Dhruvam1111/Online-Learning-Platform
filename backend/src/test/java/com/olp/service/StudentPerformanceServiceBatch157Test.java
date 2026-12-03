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
class StudentPerformanceServiceBatch157Test {

    final StudentPerformanceReadRepository read=mock(StudentPerformanceReadRepository.class);final StudentPerformanceService service=new StudentPerformanceService(read,mock(UserRepository.class),mock(CourseProgressService.class),mock(QuizAttemptAnswerRepository.class),mock(ExamAttemptAnswerRepository.class),mock(ExamQuestionRepository.class));
    User student(){User u=new User();u.setId(7);u.setRole("student");return u;}
    ExamAttempt attempt(int courseId,java.math.BigDecimal total){Course c=new Course();c.setId(courseId);c.setTitle("Networks");Exam e=new Exam();e.setId(11);e.setTitle("Exam");e.setCourse(c);e.setMaxMarks(new java.math.BigDecimal("20"));e.setResultsPublished(true);e.setResultsWithheld(false);ExamAttempt a=new ExamAttempt();a.setId(15);a.setExam(e);a.setTotalMarks(total);a.setObtainedMarks(new java.math.BigDecimal("10"));a.setSubmittedAt(LocalDateTime.of(2026,1,1,10,0));a.setIsPublished(true);return a;}
    @Test void zeroAndNullAttemptTotalsUseExamMaximum(){when(read.exams(7)).thenReturn(List.of(attempt(9,java.math.BigDecimal.ZERO),attempt(9,null)));var rows=service.history(student(),null);assertEquals(2,rows.size());for(var row:rows)assertEquals(50.0,row.percentage(),0.0001);}
    @Test void courseFilterExcludesOtherPublishedResults(){when(read.existsByStudentIdAndCourseId(7,9)).thenReturn(true);when(read.exams(7)).thenReturn(List.of(attempt(9,java.math.BigDecimal.TEN),attempt(10,java.math.BigDecimal.TEN)));var rows=service.history(student(),9);assertEquals(1,rows.size());assertEquals(9,rows.get(0).courseId());assertEquals(100.0,rows.get(0).percentage(),0.0001);}
    @Test void filteredHistoryRequiresEnrollment(){assertThrows(org.springframework.security.access.AccessDeniedException.class,()->service.history(student(),9));verify(read,never()).exams(anyInt());}
    @Test void withheldOrMissingSubmissionIsNotVisible(){ExamAttempt a=attempt(9,java.math.BigDecimal.TEN);a.getExam().setResultsWithheld(true);ExamAttempt b=attempt(9,java.math.BigDecimal.TEN);b.setSubmittedAt(null);when(read.exams(7)).thenReturn(List.of(a,b));assertTrue(service.history(student(),null).isEmpty());}

}
