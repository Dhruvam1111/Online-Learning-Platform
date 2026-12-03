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
class GradingResultVersioningServiceBatch127Test {

    final GradingResultVersionRepository versions=mock(GradingResultVersionRepository.class);
    final QuizAttemptAnswerRepository answers=mock(QuizAttemptAnswerRepository.class);
    final QuizAttemptRepository attempts=mock(QuizAttemptRepository.class);
    final GradingResultVersioningService service=new GradingResultVersioningService(versions,answers,attempts,mock(CourseRepository.class),mock(CourseInstructorRepository.class),mock(UserRepository.class));
    User admin(){User u=new User();u.setId(7);u.setRole("admin");u.setAccountStatus("active");return u;}
    GradeOverrideRequest request(){return new GradeOverrideRequest(java.math.BigDecimal.ONE,"Correct marking");}
    @Test void missingAnswerCannotBeOverridden(){when(answers.findByIdWithDetails(9)).thenReturn(Optional.empty());assertEquals("Submission answer not found with id: 9",assertThrows(ResourceNotFoundException.class,()->service.overrideAnswerGrade(admin(),9,request())).getMessage());verifyNoInteractions(versions);}
    @Test void missingAttemptCannotBeOverridden(){when(attempts.findById(9)).thenReturn(Optional.empty());assertEquals("Quiz attempt not found with id: 9",assertThrows(ResourceNotFoundException.class,()->service.overrideAttemptGrade(admin(),9,request())).getMessage());verifyNoInteractions(versions);}
    @Test void missingAnswerHasNoVersionHistory(){when(answers.findByIdWithDetails(9)).thenReturn(Optional.empty());assertEquals("Submission answer not found with id: 9",assertThrows(ResourceNotFoundException.class,()->service.getAnswerVersionHistory(admin(),9)).getMessage());verifyNoInteractions(versions);}

}
