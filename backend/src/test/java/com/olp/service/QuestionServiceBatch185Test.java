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
class QuestionServiceBatch185Test {

    final QuestionRepository questions=mock(QuestionRepository.class);final CourseRepository courses=mock(CourseRepository.class);final QuestionService service=new QuestionService(questions,courses,mock(CourseInstructorRepository.class),mock(UserRepository.class));final User admin=new User();final Question q=new Question();
    void setup(){admin.setId(184);admin.setRole("admin");admin.setAccountStatus("active");q.setId(185);q.setCreatedBy(admin);q.setQuestionType(QuestionType.DESCRIPTIVE);q.setQuestionText("Explain routing");when(questions.findByIdWithDetails(185)).thenReturn(Optional.of(q));}
    @Test void descriptiveQuestionWithoutRubricCannotRouteForManualGrading(){setup();assertEquals("A grading rubric is required before routing for manual grading",assertThrows(IllegalArgumentException.class,()->service.sendForManualGrading(admin,185," ")).getMessage());verify(questions,never()).save(any());}
    @Test void emptyVersionLineageReturnsCurrentQuestion(){setup();when(questions.findVersionLineage(185)).thenReturn(List.of());var result=service.getQuestionVersions(admin,185);assertEquals(1,result.size());assertEquals("Explain routing",result.get(0).getQuestionText());}
    @Test void courseScopedQuestionBankUsesCourseQuery(){setup();Course c=new Course();c.setId(186);when(courses.findById(186)).thenReturn(Optional.of(c));var filter=new QuestionBankFilterRequest();filter.setCourseId(186);when(questions.findByCourseIdOrderByCreatedAtDesc(186)).thenReturn(List.of());assertTrue(service.searchQuestionBank(admin,filter).isEmpty());verify(questions).findByCourseIdOrderByCreatedAtDesc(186);verify(questions,never()).findAccessibleByInstructorId(anyInt());}
    @Test void multipleSelectRejectsAnswerOutsideOptions(){setup();var req=new QuestionRequest();req.setQuestionText("Select an answer");req.setQuestionType("MULTIPLE_SELECT");req.setOptions(List.of("A","B"));req.setCorrectAnswers(List.of("C"));assertEquals("Correct answer 'C' must match one of the provided options",assertThrows(IllegalArgumentException.class,()->service.createQuestion(admin,req)).getMessage());verify(questions,never()).save(any());}

}
