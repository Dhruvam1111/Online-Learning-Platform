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
class QuizServiceBatch137Test {

    final QuizRepository quizzes=mock(QuizRepository.class);
    final QuizQuestionRepository links=mock(QuizQuestionRepository.class);
    final CourseRepository courses=mock(CourseRepository.class);
    final QuizService service=new QuizService(quizzes,mock(QuestionRepository.class),links,courses,mock(CourseModuleRepository.class),mock(LessonRepository.class),mock(CourseInstructorRepository.class),mock(UserRepository.class));
    final LocalDateTime now=LocalDateTime.of(2030,1,1,12,0);
    User admin(){User u=new User();u.setId(7);u.setRole("admin");u.setAccountStatus("active");return u;}
    Quiz quiz(){Course c=new Course();c.setId(2);Quiz q=new Quiz();q.setId(3);q.setCourse(c);q.setTitle("Quiz");q.setStatus(QuizStatus.PUBLISHED);q.setTotalMarks(java.math.BigDecimal.ZERO);return q;}
    @Test void futurePublishedQuizIsNotYetAvailable(){Quiz q=quiz();q.setAvailableFrom(now.plusHours(1));var response=service.buildQuizSettingsResponse(q,List.of(),now,null);assertFalse(response.isCurrentlyAvailable());assertEquals("Quiz opens at "+q.getAvailableFrom(),response.getAvailabilityMessage());}
    @Test void pastPublishedQuizIsClosed(){Quiz q=quiz();q.setAvailableUntil(now.minusHours(1));var response=service.buildQuizSettingsResponse(q,List.of(),now,null);assertFalse(response.isCurrentlyAvailable());assertEquals("Quiz closed at "+q.getAvailableUntil(),response.getAvailabilityMessage());}
    @Test void listByStatusUsesFilteredRepository(){when(quizzes.findByAssociatedInstructorIdAndStatus(7,QuizStatus.PUBLISHED)).thenReturn(List.of());assertTrue(service.getMyQuizzes(admin(),"PUBLISHED").isEmpty());verify(quizzes).findByAssociatedInstructorIdAndStatus(7,QuizStatus.PUBLISHED);verify(quizzes,never()).findByAssociatedInstructorId(anyInt());}
    @Test void settingsPersistExplicitMarkingFlags(){Quiz q=quiz();q.setStatus(QuizStatus.DRAFT);q.setMaxAttempts(null);when(quizzes.findByIdWithDetails(3)).thenReturn(Optional.of(q));when(courses.findById(2)).thenReturn(Optional.of(q.getCourse()));when(links.findByQuizIdOrderByOrderIndexAsc(3)).thenReturn(List.of());when(quizzes.save(q)).thenReturn(q);QuizSettingsRequest r=new QuizSettingsRequest();r.setFeedbackReleased(true);r.setNegativeMarking(true);r.setPartialMarking(true);r.setNumericTolerance(new java.math.BigDecimal("0.05"));r.setIsExam(true);r.setShowCorrectAnswers(false);r.setShowFeedback(false);service.configureQuizSettings(admin(),3,r);assertEquals(1,q.getMaxAttempts());assertTrue(q.getFeedbackReleased());assertTrue(q.getNegativeMarking());assertTrue(q.getPartialMarking());assertEquals(new java.math.BigDecimal("0.05"),q.getNumericTolerance());assertTrue(q.getIsExam());assertFalse(q.getShowCorrectAnswers());assertFalse(q.getShowFeedback());verify(quizzes).save(q);}

}
