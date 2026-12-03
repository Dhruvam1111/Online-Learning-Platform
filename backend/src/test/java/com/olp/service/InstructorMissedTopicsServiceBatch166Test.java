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
class InstructorMissedTopicsServiceBatch166Test {

    final CourseRepository courses=mock(CourseRepository.class);final QuizAttemptAnswerRepository quizzes=mock(QuizAttemptAnswerRepository.class);final ExamAttemptAnswerRepository exams=mock(ExamAttemptAnswerRepository.class);final InstructorMissedTopicsService service=new InstructorMissedTopicsService(courses,mock(CourseInstructorRepository.class),quizzes,exams,mock(ReportedQuestionRepository.class),mock(UserRepository.class));
    final User admin=new User();final Course course=new Course();
    void setup(){admin.setId(1);admin.setRole("admin");course.setId(2);course.setTitle("Networks");when(courses.findById(2)).thenReturn(Optional.of(course));}
    @Test void ignoresBrokenAnswerRowsAndCountsAwardedZeroBlankExamAnswer(){setup();Question q=new Question();q.setId(4);q.setQuestionText("Routing");q.setDefaultMarks(java.math.BigDecimal.TEN);ExamAttemptAnswer a=new ExamAttemptAnswer(null,q," ",LocalDateTime.of(2026,1,1,0,0));a.setMarksAwarded(java.math.BigDecimal.ZERO);when(quizzes.findSubmittedAnswersForAnalytics(2,null,false,null,null)).thenReturn(Arrays.asList(null,new QuizAttemptAnswer()));when(exams.findSubmittedAnswersForAnalytics(2,null,false,null,null)).thenReturn(Arrays.asList(null,new ExamAttemptAnswer(),a));var rows=service.getMissedQuestions(admin,2,5,"ALL",null,null,null,false,false,30.0,3);assertEquals(1,rows.size());assertEquals(4,rows.get(0).getQuestionId());assertEquals(1L,rows.get(0).getUnansweredCount());assertEquals(1L,rows.get(0).getMissedCount());}
    @Test void deletedCourseCannotProvideAnalytics(){setup();course.setDeleted(true);assertThrows(ResourceNotFoundException.class,()->service.getMissedQuestions(admin,2,5,"ALL",null,null,null,false,false,null,null));verifyNoInteractions(quizzes,exams);}

}
