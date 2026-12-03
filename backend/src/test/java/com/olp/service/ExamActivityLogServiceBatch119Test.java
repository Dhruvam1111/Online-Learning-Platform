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
class ExamActivityLogServiceBatch119Test {

    @Test void nonexistentAttemptCannotExposeQuestions(){ExamAttemptRepository attempts=mock(ExamAttemptRepository.class);ExamQuestionRepository questions=mock(ExamQuestionRepository.class);ExamActivityLogService service=new ExamActivityLogService(attempts,mock(ExamMonitoringLogRepository.class),mock(ExamMonitoringConfigRepository.class),questions,mock(CourseInstructorRepository.class));when(attempts.findById(6)).thenReturn(Optional.empty());User student=new User();student.setId(1);assertEquals("Exam attempt not found: 6",assertThrows(ResourceNotFoundException.class,()->service.getStudentAttemptQuestions(student,6)).getMessage());verifyNoInteractions(questions);}

}
