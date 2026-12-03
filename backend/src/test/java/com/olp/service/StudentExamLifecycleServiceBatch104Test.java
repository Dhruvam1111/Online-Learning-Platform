package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.service.*;
import com.olp.exception.*;
import com.olp.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.context.ApplicationEventPublisher;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class StudentExamLifecycleServiceBatch104Test {

    final StudentExamAttemptReadRepository attempts=mock(StudentExamAttemptReadRepository.class);
    final ExamAttemptAnswerRepository answers=mock(ExamAttemptAnswerRepository.class);
    final QuestionRepository questions=mock(QuestionRepository.class);
    final StudentExamLifecycleService service=new StudentExamLifecycleService(mock(StudentExamReadRepository.class),attempts,answers,mock(ExamQuestionRepository.class),questions,mock(ExamService.class));
    User student(int id){User u=new User();u.setId(id);u.setRole("student");return u;}
    ExamAttempt attempt(User u,String status){ExamAttempt a=new ExamAttempt();a.setId(9);a.setStudent(u);a.setStatus(status);a.setExpiresAt(LocalDateTime.of(2030,1,1,13,0));Exam e=new Exam();e.setId(3);a.setExam(e);return a;}
    @Test void gradedAttemptCannotBeSubmittedAgain(){User u=student(1);ExamAttempt a=attempt(u,"GRADED");when(attempts.findLocked(9)).thenReturn(Optional.of(a));assertEquals(org.springframework.http.HttpStatus.CONFLICT,assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.submit(u,9)).getStatusCode());verify(attempts,never()).save(any());}
    @Test void resultCannotBeReadByDifferentStudent(){ExamAttempt a=attempt(student(2),"GRADED");when(attempts.findById(9)).thenReturn(Optional.of(a));assertThrows(AccessDeniedException.class,()->service.result(student(1),9));verifyNoInteractions(answers);}
    @Test void missingReadAndLockedAttemptsReturnNotFound(){User u=student(1);assertEquals(org.springframework.http.HttpStatus.NOT_FOUND,assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.result(u,9)).getStatusCode());assertEquals(org.springframework.http.HttpStatus.NOT_FOUND,assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.attempt(u,9)).getStatusCode());}
    @Test void randomizedQuestionMissingFromRepositoryCannotBeSaved(){User u=student(1);service.setClock(Clock.fixed(Instant.parse("2030-01-01T12:00:00Z"),ZoneOffset.UTC));ExamAttempt a=attempt(u,"IN_PROGRESS");a.setQuestionOrder("5, 6");when(attempts.findLocked(9)).thenReturn(Optional.of(a));assertEquals(org.springframework.http.HttpStatus.NOT_FOUND,assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.save(u,9,new com.olp.dto.StudentExamAnswerRequest(6,"answer"))).getStatusCode());verifyNoInteractions(answers);}
    @Test void resetClockAndStudentRoleGuard(){service.setClock(null);assertNotNull(ReflectionTestUtils.getField(service,"clock"));User u=student(1);u.setRole("instructor");assertThrows(AccessDeniedException.class,()->service.attempt(u,9));verifyNoInteractions(attempts);}

}
