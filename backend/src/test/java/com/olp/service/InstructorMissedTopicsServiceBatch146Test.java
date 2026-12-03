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
class InstructorMissedTopicsServiceBatch146Test {

    final CourseRepository courses=mock(CourseRepository.class);final InstructorMissedTopicsService service=new InstructorMissedTopicsService(courses,mock(CourseInstructorRepository.class),mock(QuizAttemptAnswerRepository.class),mock(ExamAttemptAnswerRepository.class),mock(ReportedQuestionRepository.class),mock(UserRepository.class));
    User user(String role,String status){User u=new User();u.setId(1);u.setRole(role);u.setAccountStatus(status);return u;}
    MissedTopicsAnalyticsResponse query(User u){return service.getMissedTopicsAnalytics(u,2,10,null,null,null,null,false,null,null);}
    @Test void studentCannotReadInstructorAnalytics(){assertEquals("Access denied: only instructors or admins can view missed-topic analytics",assertThrows(org.springframework.security.access.AccessDeniedException.class,()->query(user("student","active"))).getMessage());verifyNoInteractions(courses);}
    @Test void inactiveInstructorCannotReadAnalytics(){assertEquals("Access denied: instructor account is not active",assertThrows(org.springframework.security.access.AccessDeniedException.class,()->query(user("instructor","suspended"))).getMessage());verifyNoInteractions(courses);}

}
