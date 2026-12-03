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
class StudentExamLifecycleServiceBatch129Test {

    final StudentExamAttemptReadRepository attempts=mock(StudentExamAttemptReadRepository.class);
    final ExamAttemptAnswerRepository answers=mock(ExamAttemptAnswerRepository.class);
    final StudentExamLifecycleService service=new StudentExamLifecycleService(mock(StudentExamReadRepository.class),attempts,answers,mock(ExamQuestionRepository.class),mock(QuestionRepository.class),mock(ExamService.class));
    @Test void stateIncludesPersistedAnswerAndRemainingTime(){
        User u=new User();u.setId(1);u.setRole("student");
        Exam exam=new Exam();exam.setId(2);ExamAttempt a=new ExamAttempt();a.setId(3);a.setStudent(u);a.setExam(exam);a.setStatus("IN_PROGRESS");
        LocalDateTime now=LocalDateTime.of(2030,1,1,12,0);a.setExpiresAt(now.plusMinutes(5));service.setClock(Clock.fixed(now.toInstant(ZoneOffset.UTC),ZoneOffset.UTC));
        Question q=new Question();q.setId(4);ExamAttemptAnswer answer=new ExamAttemptAnswer(a,q,"B",now.minusSeconds(10));
        when(attempts.findLocked(3)).thenReturn(Optional.of(a));when(answers.findAnswers(3)).thenReturn(List.of(answer));
        var state=service.attempt(u,3);assertEquals(300L,state.remainingSeconds());assertEquals(List.of(new StudentExamDtos.SavedAnswer(4,"B",now.minusSeconds(10))),state.savedAnswers());verify(attempts,never()).save(any());
    }

}
