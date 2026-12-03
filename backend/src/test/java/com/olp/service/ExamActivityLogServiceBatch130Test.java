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
class ExamActivityLogServiceBatch130Test {

    final ExamAttemptRepository attempts=mock(ExamAttemptRepository.class);
    final ExamQuestionRepository questions=mock(ExamQuestionRepository.class);
    final ExamActivityLogService service=new ExamActivityLogService(attempts,mock(ExamMonitoringLogRepository.class),mock(ExamMonitoringConfigRepository.class),questions,mock(CourseInstructorRepository.class));
    @Test void duplicateQuestionLinksKeepFirstAndUseSavedOrder(){User u=new User();u.setId(1);Exam exam=new Exam();exam.setId(2);ExamAttempt a=new ExamAttempt();a.setId(3);a.setStudent(u);a.setExam(exam);a.setQuestionOrder("5, invalid, 4");a.setOptionShuffleMap("{\"5\":[1,0]}");Question q4=new Question();q4.setId(4);q4.setQuestionText("Fourth");Question q5=new Question();q5.setId(5);q5.setQuestionText("Fifth");q5.setOptionsJson("[\"A\",\"B\"]");ExamQuestion first=new ExamQuestion(exam,q5,1,java.math.BigDecimal.ONE,2);first.setId(9);ExamQuestion duplicate=new ExamQuestion(exam,q5,1,java.math.BigDecimal.TEN,3);duplicate.setId(10);ExamQuestion other=new ExamQuestion(exam,q4,1,java.math.BigDecimal.ONE,1);when(attempts.findById(3)).thenReturn(Optional.of(a));when(questions.findByExamIdOrderByOrderIndexAsc(2)).thenReturn(List.of(other,first,duplicate));var result=service.getStudentAttemptQuestions(u,3);assertEquals(List.of(5,4),result.stream().map(ExamQuestionItemDto::getQuestionId).toList());assertEquals(9,result.get(0).getId());assertEquals("[\"B\",\"A\"]",result.get(0).getOptionsJson());assertEquals(1,result.get(0).getOrderIndex());}

}
