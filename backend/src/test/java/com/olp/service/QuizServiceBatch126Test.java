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
class QuizServiceBatch126Test {

    final QuizRepository quizzes=mock(QuizRepository.class);
    final QuestionRepository questions=mock(QuestionRepository.class);
    final QuizQuestionRepository links=mock(QuizQuestionRepository.class);
    final CourseRepository courses=mock(CourseRepository.class);
    final QuizService service=new QuizService(quizzes,questions,links,courses,mock(CourseModuleRepository.class),mock(LessonRepository.class),mock(CourseInstructorRepository.class),mock(UserRepository.class));
    User admin(){User u=new User();u.setId(7);u.setRole("admin");u.setAccountStatus("active");return u;}
    Quiz quiz(){Course c=new Course();c.setId(2);c.setTitle("Networks");Quiz q=new Quiz();q.setId(3);q.setCourse(c);q.setTitle("Routing");when(quizzes.findByIdWithDetails(3)).thenReturn(Optional.of(q));when(courses.findById(2)).thenReturn(Optional.of(c));return q;}
    @Test void readQuizWithQuestion(){Quiz q=quiz();Question question=new Question();question.setId(4);question.setDefaultMarks(java.math.BigDecimal.TEN);QuizQuestion link=new QuizQuestion(q,question,1,null,null,true);when(links.findByQuizIdOrderByOrderIndexAsc(3)).thenReturn(List.of(link));QuizResponse response=service.getQuizById(admin(),3);assertEquals("Routing",response.getTitle());assertEquals(1,response.getQuestions().size());assertEquals(java.math.BigDecimal.TEN,response.getQuestions().get(0).getEffectiveMarks());}
    @Test void readQuizQuestionsWithOverride(){Quiz q=quiz();Question question=new Question();question.setId(4);question.setDefaultMarks(java.math.BigDecimal.TEN);QuizQuestion link=new QuizQuestion(q,question,1,java.math.BigDecimal.ONE,null,true);when(links.findByQuizIdOrderByOrderIndexAsc(3)).thenReturn(List.of(link));var result=service.getQuizQuestions(admin(),3);assertEquals(1,result.size());assertEquals(4,result.get(0).getQuestionId());assertEquals(java.math.BigDecimal.ONE,result.get(0).getEffectiveMarks());}
    @Test void cannotAttachMissingBankQuestion(){quiz();QuizQuestionRequest request=new QuizQuestionRequest();request.setQuestionId(9);when(questions.findById(9)).thenReturn(Optional.empty());assertEquals("Question not found with id: 9",assertThrows(ResourceNotFoundException.class,()->service.addQuestionToQuiz(admin(),3,request)).getMessage());verify(links,never()).save(any());}

}
