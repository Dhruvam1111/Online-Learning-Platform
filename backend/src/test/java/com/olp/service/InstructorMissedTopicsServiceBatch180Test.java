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
class InstructorMissedTopicsServiceBatch180Test {

    final ReportedQuestionRepository reports=mock(ReportedQuestionRepository.class);
    final InstructorMissedTopicsService service=new InstructorMissedTopicsService(mock(CourseRepository.class),mock(CourseInstructorRepository.class),mock(QuizAttemptAnswerRepository.class),mock(ExamAttemptAnswerRepository.class),reports,mock(UserRepository.class));
    @Test void reportedCountsMergeDuplicatesAndIgnoreIncompleteRows(){ReportedQuestion a=new ReportedQuestion();a.setQuestionId(73);a.setReportCount(null);ReportedQuestion b=new ReportedQuestion();b.setQuestionId(73);b.setReportCount(4);ReportedQuestion missing=new ReportedQuestion();missing.setQuestionId(null);when(reports.findByCourseId(72)).thenReturn(Arrays.asList(null,missing,a,b));Map<Integer,Integer> result=org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"loadReportedCounts",72);assertEquals(Map.of(73,5),result);}
    @Test void nullReportListIsTreatedAsEmpty(){when(reports.findByCourseId(72)).thenReturn(null);Map<Integer,Integer> result=org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"loadReportedCounts",72);assertTrue(result.isEmpty());}

}
