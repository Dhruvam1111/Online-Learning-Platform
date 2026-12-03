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
class ReportedQuestionReviewServiceBatch127Test {

    final ReportedQuestionRepository reports=mock(ReportedQuestionRepository.class);
    final ReportedQuestionReviewService service=new ReportedQuestionReviewService(reports,mock(StudentQuestionReportRepository.class),mock(QuestionRepository.class),mock(ExamRepository.class),mock(QuizRepository.class),mock(ExamAttemptRepository.class),mock(QuizAttemptRepository.class),mock(CourseRepository.class),mock(CourseInstructorRepository.class),mock(UserRepository.class),mock(ApplicationEventPublisher.class));
    User instructor(){User u=new User();u.setId(7);u.setRole("instructor");u.setAccountStatus("active");return u;}
    @Test void missingReportDetails(){when(reports.findById(9)).thenReturn(Optional.empty());assertEquals("Reported question not found with id: 9",assertThrows(ResourceNotFoundException.class,()->service.getReportDetails(instructor(),9)).getMessage());}
    @Test void missingReportAffectedCount(){when(reports.findById(9)).thenReturn(Optional.empty());assertEquals("Reported question not found with id: 9",assertThrows(ResourceNotFoundException.class,()->service.getAffectedAttemptsCount(instructor(),9)).getMessage());}

}
