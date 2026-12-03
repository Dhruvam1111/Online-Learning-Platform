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
class QuestionServiceBatch122Test {

    final QuestionRepository questions=mock(QuestionRepository.class);
    final CourseRepository courses=mock(CourseRepository.class);
    final QuestionService service=new QuestionService(questions,courses,mock(CourseInstructorRepository.class),mock(UserRepository.class));
    User instructor(){User u=new User();u.setId(1);u.setRole("instructor");u.setAccountStatus("active");return u;}
    Question question(int id,QuestionType type,boolean manual){Question q=new Question();q.setId(id);q.setQuestionType(type);q.setRequiresManualGrading(manual);return q;}
    @Test void filtersAccessibleQuestionsByTypeAndManualGrading(){Question a=question(1,QuestionType.MULTIPLE_CHOICE,false);Question b=question(2,QuestionType.MULTIPLE_CHOICE,true);Question c=question(3,QuestionType.DESCRIPTIVE,false);when(questions.findAccessibleByInstructorId(1)).thenReturn(List.of(a,b,c));assertEquals(List.of(2),service.getQuestions(instructor(),null,"MULTIPLE_CHOICE",true).stream().map(QuestionResponse::getId).toList());assertEquals(List.of(2,3),service.getQuestions(instructor(),null,null,true).stream().map(QuestionResponse::getId).toList());assertEquals(List.of(1,2,3),service.getQuestions(instructor(),null," ",false).stream().map(QuestionResponse::getId).toList());}
    @Test void deletedCourseCannotListQuestions(){assertEquals("Course not found with id: 9",assertThrows(ResourceNotFoundException.class,()->service.getQuestions(instructor(),9,null,null)).getMessage());verifyNoInteractions(questions);}

}
