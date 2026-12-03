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
class QuizServiceBatch181Test {

    final QuizRepository quizzes=mock(QuizRepository.class);final QuizQuestionRepository links=mock(QuizQuestionRepository.class);final CourseRepository courses=mock(CourseRepository.class);
    final QuizService service=new QuizService(quizzes,mock(QuestionRepository.class),links,courses,mock(CourseModuleRepository.class),mock(LessonRepository.class),mock(CourseInstructorRepository.class),mock(UserRepository.class));
    final Quiz quiz=new Quiz(); final QuizQuestion link=new QuizQuestion(); final User admin=new User();
    void setup(){admin.setId(81);admin.setRole("admin");admin.setAccountStatus("active");Course c=new Course();c.setId(82);quiz.setId(83);quiz.setCourse(c);Question q=new Question();q.setId(84);q.setQuestionText("Question");q.setDefaultMarks(java.math.BigDecimal.ONE);link.setId(85);link.setQuiz(quiz);link.setQuestion(q);when(quizzes.findByIdWithDetails(83)).thenReturn(Optional.of(quiz));when(courses.findById(82)).thenReturn(Optional.of(c));when(links.findByIdAndQuizId(85,83)).thenReturn(Optional.of(link));when(links.save(link)).thenReturn(link);when(links.findByQuizIdOrderByOrderIndexAsc(83)).thenReturn(List.of(link));}
    @Test void updateQuestionAppliesMarkingAndOrderingOverrides(){setup();QuizQuestionRequest req=new QuizQuestionRequest();req.setMarks(java.math.BigDecimal.TEN);req.setNegativeMarks(java.math.BigDecimal.ONE);req.setIsRequired(false);req.setOrderIndex(4);var result=service.updateQuizQuestion(admin,83,85,req);assertEquals(java.math.BigDecimal.TEN,result.getEffectiveMarks());assertEquals(java.math.BigDecimal.ONE,result.getEffectiveNegativeMarks());assertFalse(result.getIsRequired());assertEquals(4,result.getOrderIndex());assertEquals(java.math.BigDecimal.TEN,quiz.getTotalMarks());verify(quizzes).save(quiz);}
    @Test void emptyReorderRequestIsRejected(){setup();assertEquals("Ordered quiz-question IDs list cannot be empty",assertThrows(IllegalArgumentException.class,()->service.reorderQuizQuestions(admin,83,null)).getMessage());verifyNoInteractions(links);}
    @Test void nullQuestionCollectionHasZeroTotalMarks(){assertEquals(java.math.BigDecimal.ZERO,service.calculateTotalMarks(null));}

}
