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
class DescriptiveGradingServiceBatch211Test {

    @Test void validQuizFilterReachesRepository(){QuizAttemptAnswerRepository answers=mock(QuizAttemptAnswerRepository.class);QuizRepository quizzes=mock(QuizRepository.class);CourseRepository courses=mock(CourseRepository.class);var service=new DescriptiveGradingService(answers,mock(QuizAttemptRepository.class),quizzes,courses,mock(CourseInstructorRepository.class),mock(UserRepository.class));User admin=new User();admin.setId(211);admin.setRole("admin");Course c=new Course();c.setId(212);Quiz q=new Quiz();q.setId(213);q.setCourse(c);when(courses.findById(212)).thenReturn(Optional.of(c));when(quizzes.findByIdWithDetails(213)).thenReturn(Optional.of(q));assertTrue(service.getGradingQueue(admin,212,213,"UNGRADED").isEmpty());verify(answers).findDescriptiveGradingQueue(Set.of(212),212,213,EvaluationStatus.MANUAL_GRADING_REQUIRED);}

}
