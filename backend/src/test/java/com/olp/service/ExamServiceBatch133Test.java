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
class ExamServiceBatch133Test {

    final ExamRepository exams=mock(ExamRepository.class);
    final ExamQuestionRepository links=mock(ExamQuestionRepository.class);
    final ExamAttemptRepository attempts=mock(ExamAttemptRepository.class);
    final ExamService service=new ExamService(exams,links,attempts,mock(CourseRepository.class),mock(CourseInstructorRepository.class),mock(EnrollmentRepository.class),null,null,mock(QuestionRepository.class),mock(UserRepository.class),mock(ApplicationEventPublisher.class));
    final LocalDateTime now=LocalDateTime.of(2030,1,1,12,0);
    final User student=new User();
    final Exam exam=new Exam();
    @org.junit.jupiter.api.BeforeEach void setup(){
        student.setId(1); student.setRole("student"); Course c=new Course();c.setId(2);exam.setId(3);exam.setCourse(c);exam.setTitle("Exam");exam.setRequireEnrollment(false);exam.setRequirePrerequisites(false);exam.setDurationMinutes(30);exam.setStartWindow(now.minusHours(1));exam.setEndWindow(now.plusHours(1));exam.setMaxMarks(java.math.BigDecimal.TEN);exam.setIsRandomized(false);service.setClock(Clock.fixed(now.toInstant(ZoneOffset.UTC),ZoneOffset.UTC));
        Question a=new Question();a.setId(4);a.setQuestionText("A");a.setQuestionType(null);Question b=new Question();b.setId(5);b.setQuestionText("B");b.setQuestionType(QuestionType.TRUE_FALSE);ExamQuestion first=new ExamQuestion(exam,a,1,java.math.BigDecimal.ONE,1);first.setId(7);ExamQuestion second=new ExamQuestion(exam,b,1,java.math.BigDecimal.ONE,2);second.setId(8);
        when(exams.findById(3)).thenReturn(Optional.of(exam));when(links.findByExamIdOrderByOrderIndexAsc(3)).thenReturn(List.of(first,second));
    }
    void assertQuestions(ExamStartResponse response){assertEquals(List.of(4,5),response.getQuestions().stream().map(ExamQuestionItemDto::getQuestionId).toList());assertEquals("MULTIPLE_CHOICE",response.getQuestions().get(0).getQuestionType());assertEquals("TRUE_FALSE",response.getQuestions().get(1).getQuestionType());}
    @Test void newNonRandomizedAttemptReturnsQuestions(){when(attempts.save(any(ExamAttempt.class))).thenAnswer(i->{ExamAttempt a=i.getArgument(0);a.setId(9);return a;});var result=service.startExam(student,3);assertQuestions(result);assertEquals(9,result.getAttemptId());assertEquals(1800L,result.getRemainingSeconds());verify(attempts).save(any(ExamAttempt.class));}
    @Test void resumingAttemptReturnsQuestionsWithoutCreatingAnotherAttempt(){ExamAttempt a=new ExamAttempt(exam,student,1,now.minusMinutes(5),now.plusMinutes(25));a.setId(10);when(attempts.findActiveAttempts(3,1)).thenReturn(List.of(a));var result=service.startExam(student,3);assertQuestions(result);assertEquals(10,result.getAttemptId());assertEquals(1500L,result.getRemainingSeconds());verify(attempts,never()).save(any());}

}
