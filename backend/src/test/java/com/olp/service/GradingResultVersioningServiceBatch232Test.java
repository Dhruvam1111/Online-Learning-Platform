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
class GradingResultVersioningServiceBatch232Test {

    @Test void absentLegacyMarksAreTreatedAsZeroForRangeAndDuplicateChecks(){QuizAttemptAnswerRepository answers=mock(QuizAttemptAnswerRepository.class);QuizAttemptRepository attempts=mock(QuizAttemptRepository.class);GradingResultVersionRepository versions=mock(GradingResultVersionRepository.class);var s=new GradingResultVersioningService(versions,answers,attempts,null,null,null);User admin=new User();admin.setId(1);admin.setRole("admin");Course c=new Course();c.setId(2);Quiz q=mock(Quiz.class);when(q.getCourse()).thenReturn(c);QuizAttempt a=mock(QuizAttempt.class);when(a.getQuiz()).thenReturn(q);QuizAttemptAnswer ans=mock(QuizAttemptAnswer.class);when(ans.getAttempt()).thenReturn(a);when(answers.findByIdWithDetails(3)).thenReturn(Optional.of(ans));when(attempts.findById(4)).thenReturn(Optional.of(a));for(java.math.BigDecimal score:List.of(java.math.BigDecimal.ONE,java.math.BigDecimal.ZERO)){GradeOverrideRequest r=new GradeOverrideRequest(score,"Correct grading");assertThrows(IllegalArgumentException.class,()->s.overrideAnswerGrade(admin,3,r));assertThrows(IllegalArgumentException.class,()->s.overrideAttemptGrade(admin,4,r));}verifyNoInteractions(versions);}

}
