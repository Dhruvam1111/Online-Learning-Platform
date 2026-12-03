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
class GradingResultVersioningServiceBatch153Test {

    final GradingResultVersionRepository versions=mock(GradingResultVersionRepository.class);final QuizAttemptRepository attempts=mock(QuizAttemptRepository.class);final GradingResultVersioningService service=new GradingResultVersioningService(versions,mock(QuizAttemptAnswerRepository.class),attempts,mock(CourseRepository.class),mock(CourseInstructorRepository.class),mock(UserRepository.class));
    final User admin=new User();
    QuizAttempt setup(){admin.setId(7);admin.setRole("admin");Course c=new Course();c.setId(9);Quiz q=new Quiz();q.setCourse(c);q.setTotalMarks(java.math.BigDecimal.TEN);QuizAttempt a=new QuizAttempt();a.setId(11);a.setQuiz(q);a.setObtainedMarks(new java.math.BigDecimal("4"));when(attempts.findById(11)).thenReturn(Optional.of(a));return a;}
    @Test void unchangedMarksAreRejectedWithoutSaving(){setup();assertEquals("New marks (4) are identical to existing attempt marks (4)",assertThrows(IllegalArgumentException.class,()->service.overrideAttemptGrade(admin,11,new GradeOverrideRequest(new java.math.BigDecimal("4"),"Review"))).getMessage());verify(versions,never()).save(any());verify(attempts,never()).save(any());}
    @Test void explicitlyPublishedOverrideUpdatesAttempt(){QuizAttempt a=setup();when(versions.save(any(GradingResultVersion.class))).thenAnswer(i->i.getArgument(0));service.overrideAttemptGrade(admin,11,new GradeOverrideRequest(new java.math.BigDecimal("7"),"Review",true));assertEquals(new java.math.BigDecimal("7"),a.getObtainedMarks());assertEquals(Boolean.TRUE,a.getIsPublished());verify(attempts).save(a);}

}
