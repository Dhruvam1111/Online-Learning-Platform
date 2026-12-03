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
class QuizServiceBatch172Test {

    final QuizRepository quizzes=mock(QuizRepository.class);final QuizQuestionRepository links=mock(QuizQuestionRepository.class);final CourseRepository courses=mock(CourseRepository.class);
    final QuizService service=new QuizService(quizzes,mock(QuestionRepository.class),links,courses,mock(CourseModuleRepository.class),mock(LessonRepository.class),mock(CourseInstructorRepository.class),mock(UserRepository.class));
    User admin(){User u=new User();u.setId(31);u.setRole("admin");u.setAccountStatus("active");return u;}
    @Test void nullCreateAndUpdateRequestsAreRejected(){User u=admin();assertEquals("Quiz request cannot be null",assertThrows(IllegalArgumentException.class,()->service.createQuiz(u,null)).getMessage());assertEquals("Quiz update request cannot be null",assertThrows(IllegalArgumentException.class,()->service.updateQuiz(u,32,null)).getMessage());verifyNoInteractions(quizzes,courses);}
    @Test void nullQuestionAndSettingsRequestsAreRejected(){User u=admin();assertEquals("Quiz question request cannot be null",assertThrows(IllegalArgumentException.class,()->service.addQuestionToQuiz(u,32,null)).getMessage());assertEquals("Quiz question update request cannot be null",assertThrows(IllegalArgumentException.class,()->service.updateQuizQuestion(u,32,33,null)).getMessage());assertEquals("Quiz settings request cannot be null",assertThrows(IllegalArgumentException.class,()->service.configureQuizSettings(u,32,null)).getMessage());verifyNoInteractions(quizzes,links);}
    @Test void nullQuizAndCourseIdsAreRejectedBeforeQueries(){User u=admin();assertEquals("Quiz ID cannot be null",assertThrows(IllegalArgumentException.class,()->service.getQuizById(u,null)).getMessage());assertEquals("Course ID cannot be null",assertThrows(IllegalArgumentException.class,()->service.verifyCourseAssociation(null,u)).getMessage());verifyNoInteractions(quizzes,courses);}

}
