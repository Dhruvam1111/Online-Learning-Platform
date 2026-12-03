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
class QuizServiceBatch192Test {

    final QuizRepository quizzes=mock(QuizRepository.class);final QuizQuestionRepository links=mock(QuizQuestionRepository.class);final CourseRepository courses=mock(CourseRepository.class);final CourseModuleRepository modules=mock(CourseModuleRepository.class);final LessonRepository lessons=mock(LessonRepository.class);
    final QuizService service=new QuizService(quizzes,mock(QuestionRepository.class),links,courses,modules,lessons,mock(CourseInstructorRepository.class),mock(UserRepository.class));final User admin=new User();final Course course=new Course();final Quiz quiz=new Quiz();
    void setup(){admin.setId(191);admin.setRole("admin");admin.setAccountStatus("active");course.setId(192);quiz.setId(193);quiz.setCourse(course);quiz.setTitle("Quiz");quiz.setStatus(QuizStatus.DRAFT);quiz.setTotalMarks(java.math.BigDecimal.ONE);quiz.setPassingMarks(java.math.BigDecimal.ZERO);when(quizzes.findByIdWithDetails(193)).thenReturn(Optional.of(quiz));when(courses.findById(192)).thenReturn(Optional.of(course));when(quizzes.save(quiz)).thenReturn(quiz);}
    void link(){Question q=new Question();q.setId(194);q.setQuestionText("Question");q.setDefaultMarks(java.math.BigDecimal.ONE);QuizQuestion l=new QuizQuestion();l.setId(195);l.setQuiz(quiz);l.setQuestion(q);when(links.findByQuizIdOrderByOrderIndexAsc(193)).thenReturn(List.of(l));}
    QuizRequest update(){QuizRequest req=new QuizRequest();req.setTitle("Updated");return req;}
    @Test void updateModulePreservesExistingCompatibleLesson(){setup();CourseModule m=new CourseModule();m.setId(194);m.setCourse(course);CourseSection section=new CourseSection();section.setModule(m);Lesson lesson=new Lesson();lesson.setSection(section);quiz.setLesson(lesson);when(modules.findByIdAndCourseId(194,192)).thenReturn(Optional.of(m));QuizRequest req=update();req.setModuleId(194);quiz.setMaxAttempts(null);service.updateQuiz(admin,193,req);assertSame(m,quiz.getModule());assertSame(lesson,quiz.getLesson());assertEquals(1,quiz.getMaxAttempts());verify(quizzes).save(quiz);}
    @Test void publishedUpdateRejectsMoreQuestionsThanLinked(){setup();link();quiz.setStatus(QuizStatus.PUBLISHED);QuizRequest req=update();req.setNumberOfQuestions(2);assertTrue(assertThrows(IllegalArgumentException.class,()->service.updateQuiz(admin,193,req)).getMessage().contains("Configured number of questions cannot exceed"));verify(quizzes,never()).save(any());}
    @Test void publishedUpdateRejectsMismatchedTotal(){setup();link();quiz.setStatus(QuizStatus.PUBLISHED);QuizRequest req=update();req.setTotalMarks(java.math.BigDecimal.TEN);assertTrue(assertThrows(IllegalArgumentException.class,()->service.updateQuiz(admin,193,req)).getMessage().contains("must equal the sum of linked question marks"));verify(quizzes,never()).save(any());}
    @Test void publishedSettingsRejectExcessQuestionCount(){setup();link();quiz.setStatus(QuizStatus.PUBLISHED);QuizSettingsRequest req=new QuizSettingsRequest();req.setNumberOfQuestions(2);assertTrue(assertThrows(IllegalArgumentException.class,()->service.configureQuizSettings(admin,193,req)).getMessage().contains("Configured number of questions cannot exceed"));verify(quizzes,never()).save(any());}
    @Test void settingsNormalizeReleaseTimingAndDefaultAttempts(){setup();link();quiz.setMaxAttempts(null);QuizSettingsRequest req=new QuizSettingsRequest();req.setAnswerReleaseTiming(" after_deadline ");req.setShowFeedback(false);req.setShowCorrectAnswers(false);req.setTotalMarks(java.math.BigDecimal.ONE);service.configureQuizSettings(admin,193,req);assertEquals("AFTER_DEADLINE",quiz.getAnswerReleaseTiming());assertEquals(1,quiz.getMaxAttempts());assertEquals(Boolean.FALSE,quiz.getShowFeedback());verify(quizzes).save(quiz);}

}
