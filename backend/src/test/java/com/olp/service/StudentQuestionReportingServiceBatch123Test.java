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
class StudentQuestionReportingServiceBatch123Test {

    @Test void savedReportMissingFromStudentHistoryIsServerError(){ReportedQuestionAlertService alerts=mock(ReportedQuestionAlertService.class);StudentQuestionReportStudentRepository reports=mock(StudentQuestionReportStudentRepository.class);ExamAttemptRepository attempts=mock(ExamAttemptRepository.class);ExamQuestionRepository questions=mock(ExamQuestionRepository.class);StudentQuestionReportingService service=new StudentQuestionReportingService(alerts,reports,attempts,mock(QuizAttemptRepository.class),questions,mock(QuizQuestionRepository.class));User student=new User();student.setId(1);student.setRole("student");Exam exam=new Exam();exam.setId(2);ExamAttempt attempt=new ExamAttempt();attempt.setExam(exam);attempt.setStudent(student);when(questions.existsByExamIdAndQuestionId(2,3)).thenReturn(true);when(attempts.findById(4)).thenReturn(Optional.of(attempt));when(reports.findMine(1)).thenReturn(List.of());StudentQuestionReportCreateRequest input=new StudentQuestionReportCreateRequest(AssessmentType.EXAM,2,3,"AMBIGUOUS","Unclear question",4);ResponseStatusException e=assertThrows(ResponseStatusException.class,()->service.submit(student,input));assertEquals(500,e.getStatusCode().value());assertEquals("Report was saved but could not be loaded",e.getReason());verify(alerts).reportQuestion(eq(student),eq(AssessmentType.EXAM),eq(2),eq(3),any(QuestionReportRequest.class));}

}
