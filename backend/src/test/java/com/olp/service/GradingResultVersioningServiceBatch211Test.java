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
class GradingResultVersioningServiceBatch211Test {

    final GradingResultVersionRepository versions=mock(GradingResultVersionRepository.class);final QuizAttemptAnswerRepository answers=mock(QuizAttemptAnswerRepository.class);final QuizAttemptRepository attempts=mock(QuizAttemptRepository.class);final GradingResultVersioningService service=new GradingResultVersioningService(versions,answers,attempts,mock(CourseRepository.class),mock(CourseInstructorRepository.class),mock(UserRepository.class));
    void override(EvaluationStatus previous,boolean publish,java.math.BigDecimal marks,EvaluationStatus expected){User admin=new User();admin.setId(211);admin.setRole("admin");Course c=new Course();c.setId(212);Quiz q=new Quiz();q.setCourse(c);QuizAttempt a=new QuizAttempt();a.setId(213);a.setQuiz(q);QuizAttemptAnswer answer=new QuizAttemptAnswer();answer.setId(214);answer.setAttempt(a);answer.setMaxMarks(java.math.BigDecimal.TEN);answer.setAwardedMarks(java.math.BigDecimal.ONE);answer.setEvaluationStatus(previous);when(answers.findByIdWithDetails(214)).thenReturn(Optional.of(answer));when(answers.findByAttemptId(213)).thenReturn(List.of(answer));when(versions.save(any(GradingResultVersion.class))).thenAnswer(i->i.getArgument(0));service.overrideAnswerGrade(admin,214,new GradeOverrideRequest(marks,"Re-evaluated",publish));assertEquals(expected,answer.getEvaluationStatus());assertEquals(marks,answer.getAwardedMarks());verify(answers).save(answer);verify(attempts).save(a);}
    @Test void publishedAnswerRemainsPublished(){override(EvaluationStatus.PUBLISHED,false,java.math.BigDecimal.TEN,EvaluationStatus.PUBLISHED);}
    @Test void zeroMarksBecomeIncorrect(){override(EvaluationStatus.PARTIALLY_CORRECT,false,java.math.BigDecimal.ZERO,EvaluationStatus.INCORRECT);}
    @Test void explicitPublishSetsPublishedStatus(){override(EvaluationStatus.CORRECT,true,java.math.BigDecimal.valueOf(5),EvaluationStatus.PUBLISHED);}

}
