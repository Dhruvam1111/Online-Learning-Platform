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
class QuizServiceBatch241Test {

    @Test void omittedNonExamSettingsUseDefaults(){
        QuizRepository quizzes=mock(QuizRepository.class);CourseRepository courses=mock(CourseRepository.class);var s=new QuizService(quizzes,mock(QuestionRepository.class),mock(QuizQuestionRepository.class),courses,mock(CourseModuleRepository.class),mock(LessonRepository.class),mock(CourseInstructorRepository.class),mock(UserRepository.class));User u=new User();u.setId(241);u.setRole("admin");u.setAccountStatus("active");Course c=new Course();c.setId(242);when(courses.findById(242)).thenReturn(Optional.of(c));when(quizzes.save(any(Quiz.class))).thenAnswer(i->{Quiz q=i.getArgument(0);q.setId(243);return q;});QuizRequest req=new QuizRequest();req.setCourseId(242);req.setTitle("Quiz");req.setIsExam(false);req.setMaxAttempts(null);req.setNumericTolerance(null);req.setShowCorrectAnswers(null);req.setShowFeedback(null);req.setAnswerReleaseTiming(null);req.setDescription("   ");var r=s.createQuiz(u,req);assertEquals(1,r.getMaxAttempts());assertEquals(0,java.math.BigDecimal.ZERO.compareTo(r.getNumericTolerance()));assertTrue(r.getShowCorrectAnswers());assertTrue(r.getShowFeedback());assertEquals("IMMEDIATELY",r.getAnswerReleaseTiming());
    }

}
