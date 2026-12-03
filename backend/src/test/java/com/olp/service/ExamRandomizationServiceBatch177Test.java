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
class ExamRandomizationServiceBatch177Test {

    final QuestionRepository questions=mock(QuestionRepository.class);
    final ExamRandomizationService service=new ExamRandomizationService(mock(ExamRepository.class),mock(ExamBlueprintRepository.class),questions,mock(CourseRepository.class),mock(CourseInstructorRepository.class),new com.fasterxml.jackson.databind.ObjectMapper());
    @Test void overlappingRulesReuseQuestionWhenUniquePoolIsExhausted(){Course c=new Course();c.setId(72);Exam e=new Exam();e.setCourse(c);Question q=new Question();q.setId(73);q.setQuestionText("Question");q.setQuestionType(null);when(questions.findByCourseIdAndTopicAndDifficulty(72,"Networks","EASY")).thenReturn(List.of(q));ExamBlueprint first=new ExamBlueprint(e,"Networks","EASY",1,java.math.BigDecimal.ONE,1);ExamBlueprint second=new ExamBlueprint(e,"Networks","EASY",1,java.math.BigDecimal.TEN,2);var result=service.generateSingleSet(e,List.of(first,second),"A",123L);assertEquals(2,result.getQuestionCount());assertEquals(0,new java.math.BigDecimal("11").compareTo(result.getTotalMarks()));assertEquals(List.of(73,73),result.getQuestions().stream().map(ExamQuestionItemDto::getQuestionId).toList());assertTrue(result.getQuestions().stream().allMatch(item->"MULTIPLE_CHOICE".equals(item.getQuestionType())));verify(questions,times(2)).findByCourseIdAndTopicAndDifficulty(72,"Networks","EASY");}

}
