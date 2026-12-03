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
class ExamRandomizationServiceBatch144Test {

    final ExamRepository exams=mock(ExamRepository.class);final ExamBlueprintRepository blueprints=mock(ExamBlueprintRepository.class);final QuestionRepository questions=mock(QuestionRepository.class);final CourseRepository courses=mock(CourseRepository.class);final CourseInstructorRepository instructors=mock(CourseInstructorRepository.class);
    final ExamRandomizationService service=new ExamRandomizationService(exams,blueprints,questions,courses,instructors,new com.fasterxml.jackson.databind.ObjectMapper());
    User setup(String role){User u=new User();u.setId(1);u.setRole(role);Course c=new Course();c.setId(2);Exam e=new Exam();e.setCourse(c);when(exams.findById(3)).thenReturn(Optional.of(e));when(courses.findById(2)).thenReturn(Optional.of(c));return u;}
    ExamBlueprintRequest rule(Integer count,java.math.BigDecimal marks){var r=new ExamBlueprintItemDto();r.setQuestionCount(count);r.setMarksPerQuestion(marks);var req=new ExamBlueprintRequest();req.setRules(List.of(r));return req;}
    @Test void zeroAndNullQuestionCountsAreRejected(){User a=setup("admin");for(Integer count:Arrays.asList(null,0))assertEquals("Question count must be at least 1",assertThrows(IllegalArgumentException.class,()->service.configureBlueprint(a,3,rule(count,java.math.BigDecimal.ONE))).getMessage());verifyNoInteractions(questions);verify(exams,never()).save(any());}
    @Test void zeroAndNullMarksAreRejected(){User a=setup("admin");for(java.math.BigDecimal marks:Arrays.asList(null,java.math.BigDecimal.ZERO))assertEquals("Marks per question must be greater than zero",assertThrows(IllegalArgumentException.class,()->service.configureBlueprint(a,3,rule(1,marks))).getMessage());verifyNoInteractions(questions);}
    @Test void unrelatedInstructorCannotReadBlueprint(){User a=setup("instructor");assertThrows(org.springframework.security.access.AccessDeniedException.class,()->service.getBlueprint(a,3));verifyNoInteractions(blueprints);}

}
