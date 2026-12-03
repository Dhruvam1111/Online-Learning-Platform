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
class QuestionServiceBatch142Test {

    final QuestionRepository questions=mock(QuestionRepository.class);final CourseRepository courses=mock(CourseRepository.class);final QuestionService service=new QuestionService(questions,courses,mock(CourseInstructorRepository.class),mock(UserRepository.class));
    User admin(){User u=new User();u.setId(1);u.setRole("admin");u.setAccountStatus("active");return u;}
    QuestionRequest request(String type){var r=new QuestionRequest();r.setQuestionText("Choose an answer");r.setQuestionType(type);r.setOptions(List.of("A"));r.setCorrectAnswer("A");return r;}
    @Test void singleOptionCannotSatisfyChoiceMinimum(){assertEquals("MULTIPLE_CHOICE questions require at least 2 distinct options",assertThrows(IllegalArgumentException.class,()->service.createQuestion(admin(),request("MULTIPLE_CHOICE"))).getMessage());verify(questions,never()).save(any());}
    @Test void singleOptionCannotSatisfyMultipleSelectMinimum(){assertEquals("MULTIPLE_SELECT questions require at least 2 distinct options",assertThrows(IllegalArgumentException.class,()->service.createQuestion(admin(),request("MULTIPLE_SELECT"))).getMessage());verify(questions,never()).save(any());}
    @Test void manualGradingByCourseUsesCourseScopedQuery(){Course c=new Course();c.setId(7);when(courses.findById(7)).thenReturn(Optional.of(c));when(questions.findManualGradingQuestionsByCourseId(7)).thenReturn(List.of());assertTrue(service.getManualGradingQuestions(admin(),7).isEmpty());verify(questions).findManualGradingQuestionsByCourseId(7);verify(questions,never()).findManualGradingQuestionsByInstructorId(anyInt());}
    @Test void missingQuestionIdRejectedBeforeRepositoryLookup(){assertEquals("Question ID cannot be null",assertThrows(IllegalArgumentException.class,()->service.getQuestionById(admin(),null)).getMessage());verifyNoInteractions(questions);}

}
