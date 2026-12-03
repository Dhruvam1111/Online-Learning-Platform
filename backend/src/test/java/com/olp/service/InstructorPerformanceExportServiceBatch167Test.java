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
class InstructorPerformanceExportServiceBatch167Test {

    final CourseRepository courses=mock(CourseRepository.class);final PerformanceExportLogRepository logs=mock(PerformanceExportLogRepository.class);final InstructorPerformanceExportService service=new InstructorPerformanceExportService(courses,mock(CourseInstructorRepository.class),mock(QuizRepository.class),mock(ExamRepository.class),mock(QuizAttemptRepository.class),mock(ExamAttemptRepository.class),mock(EnrollmentRepository.class),logs,null,null,mock(UserRepository.class));
    @Test void inactiveInstructorCannotViewExportHistory(){User u=new User();u.setId(1);u.setRole("instructor");u.setAccountStatus("suspended");assertThrows(org.springframework.security.access.AccessDeniedException.class,()->service.getCourseExportLogs(u,2));verifyNoInteractions(courses,logs);}
    @Test void deletedCourseCannotExposeExportHistory(){User u=new User();u.setId(1);u.setRole("admin");Course c=new Course();c.setId(2);c.setDeleted(true);when(courses.findById(2)).thenReturn(Optional.of(c));assertThrows(ResourceNotFoundException.class,()->service.getCourseExportLogs(u,2));verifyNoInteractions(logs);}

}
