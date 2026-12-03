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
class QuizServiceBatch160Test {

    final QuizRepository quizzes=mock(QuizRepository.class);final QuizQuestionRepository links=mock(QuizQuestionRepository.class);final CourseRepository courses=mock(CourseRepository.class);final CourseModuleRepository modules=mock(CourseModuleRepository.class);
    final QuizService service=new QuizService(quizzes,mock(QuestionRepository.class),links,courses,modules,mock(LessonRepository.class),mock(CourseInstructorRepository.class),mock(UserRepository.class));
    final User admin=new User();final Course course=new Course();final Quiz quiz=new Quiz();
    void setup(){admin.setId(7);admin.setRole("admin");admin.setAccountStatus("active");course.setId(2);quiz.setId(3);quiz.setCourse(course);when(courses.findById(2)).thenReturn(Optional.of(course));when(quizzes.findByIdWithDetails(3)).thenReturn(Optional.of(quiz));}
    @Test void courseListingWithoutFilterUsesUnfilteredQuery(){setup();when(quizzes.findByCourseIdOrderByCreatedAtDesc(2)).thenReturn(List.of());assertTrue(service.getQuizzesByCourse(admin,2," ").isEmpty());verify(quizzes).findByCourseIdOrderByCreatedAtDesc(2);}
    @Test void moduleFromDifferentCourseIsRejected(){setup();CourseModule module=new CourseModule();module.setCourse(course);when(modules.findById(4)).thenReturn(Optional.of(module));assertEquals("Module does not belong to the specified course",assertThrows(IllegalArgumentException.class,()->service.getQuizzesByModule(admin,9,4)).getMessage());verify(quizzes,never()).findByModuleIdOrderByCreatedAtDesc(anyInt());}
    @Test void emptyQuizCannotBeReordered(){setup();when(links.findByQuizIdOrderByOrderIndexAsc(3)).thenReturn(List.of());assertEquals("Quiz has no questions to reorder",assertThrows(IllegalArgumentException.class,()->service.reorderQuizQuestions(admin,3,new ReorderStructureRequest(List.of(1)))).getMessage());verify(links,never()).save(any());}
    @Test void zeroQuestionOrderIsRejected(){setup();QuizQuestion link=new QuizQuestion();when(links.findByIdAndQuizId(4,3)).thenReturn(Optional.of(link));QuizQuestionRequest req=new QuizQuestionRequest();req.setOrderIndex(0);assertEquals("Order index must be at least 1",assertThrows(IllegalArgumentException.class,()->service.updateQuizQuestion(admin,3,4,req)).getMessage());verify(links,never()).save(any());}

}
