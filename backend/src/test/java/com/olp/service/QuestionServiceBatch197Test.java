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
class QuestionServiceBatch197Test {

    final QuestionRepository questions=mock(QuestionRepository.class);final AutoGradingService grading=mock(AutoGradingService.class);final QuestionService s=new QuestionService(questions,mock(CourseRepository.class),mock(CourseInstructorRepository.class),mock(UserRepository.class),grading);final User admin=new User();final Question q=new Question();
    void setup(){admin.setId(196);admin.setRole("admin");admin.setAccountStatus("active");q.setId(197);q.setCreatedBy(admin);q.setQuestionType(QuestionType.MULTIPLE_SELECT);when(questions.findByIdWithDetails(197)).thenReturn(Optional.of(q));}
    @Test void selectedOptionsAreSerializedAndCustomPolicyPassed(){setup();QuestionEvaluationRequest req=new QuestionEvaluationRequest();req.setSelectedOptions(List.of("A","B"));GradingPolicy policy=GradingPolicy.defaultPolicy();req.setPolicy(policy);s.evaluateQuestion(admin,197,req);verify(grading).evaluateQuestion(q,"[\"A\",\"B\"]",policy);}
    @Test void serializationFailureUsesCommaSeparatedAnswer() throws Exception {setup();var mapper=mock(com.fasterxml.jackson.databind.ObjectMapper.class);org.springframework.test.util.ReflectionTestUtils.setField(s,"objectMapper",mapper);when(mapper.writeValueAsString(any())).thenThrow(new com.fasterxml.jackson.core.JsonProcessingException("failure"){});QuestionEvaluationRequest req=new QuestionEvaluationRequest();req.setSelectedOptions(List.of("A","B"));s.evaluateQuestion(admin,197,req);verify(grading).evaluateQuestion(eq(q),eq("A,B"),any(GradingPolicy.class));}
    @Test void invalidJsonSerializationReportsCause() throws Exception {var mapper=mock(com.fasterxml.jackson.databind.ObjectMapper.class);org.springframework.test.util.ReflectionTestUtils.setField(s,"objectMapper",mapper);when(mapper.writeValueAsString(any())).thenThrow(new com.fasterxml.jackson.core.JsonProcessingException("failure"){});assertEquals("Failed to serialize list to JSON",assertThrows(IllegalStateException.class,()->org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"toJson",List.of("A"))).getMessage());}

}
