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
class InstructorMissedTopicsServiceBatch213Test {

    @Test void questionsWithMissingIdentifiersAreIgnoredInBothAssessmentTypes(){CourseRepository courses=mock(CourseRepository.class);QuizAttemptAnswerRepository quizzes=mock(QuizAttemptAnswerRepository.class);ExamAttemptAnswerRepository exams=mock(ExamAttemptAnswerRepository.class);var service=new InstructorMissedTopicsService(courses,mock(CourseInstructorRepository.class),quizzes,exams,mock(ReportedQuestionRepository.class),mock(UserRepository.class));User admin=new User();admin.setId(212);admin.setRole("admin");Course c=new Course();c.setId(213);c.setTitle("Networks");when(courses.findById(213)).thenReturn(Optional.of(c));Question unidentified=new Question();QuizAttemptAnswer q=new QuizAttemptAnswer();q.setQuestion(unidentified);ExamAttemptAnswer e=new ExamAttemptAnswer(null,unidentified,"A",LocalDateTime.now());when(quizzes.findSubmittedAnswersForAnalytics(213,null,false,null,null)).thenReturn(List.of(q));when(exams.findSubmittedAnswersForAnalytics(213,null,false,null,null)).thenReturn(List.of(e));assertTrue(service.getMissedQuestions(admin,213,5,"ALL",null,null,null,false,false,30.0,3).isEmpty());verify(quizzes).findSubmittedAnswersForAnalytics(213,null,false,null,null);verify(exams).findSubmittedAnswersForAnalytics(213,null,false,null,null);}

}
