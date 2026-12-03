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
class CourseCompletionServiceBatch204Test {

    @Test void administratorCanConfigureAndMissingCertificateRepositoryReturnsEmptyPage(){var courses=mock(CourseRepository.class);var s=new CourseCompletionService(courses,mock(UserRepository.class),mock(CourseCompletionCriteriaRepository.class),null,mock(EnrollmentRepository.class),mock(LessonRepository.class),mock(LessonProgressRepository.class),mock(LectureRepository.class),mock(LectureProgressRepository.class),mock(QuizRepository.class),mock(QuizAttemptRepository.class),mock(CourseInstructorRepository.class),mock(CourseAuditService.class));User admin=new User();admin.setId(202);admin.setRole("admin");admin.setAccountStatus("active");Course c=new Course();c.setId(203);when(courses.findById(203)).thenReturn(Optional.of(c));assertDoesNotThrow(()->{org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"verifyInstructorAuthorization",c,admin);});assertTrue(s.getIssuedCertificates(admin,203,null,null,0,10).getContent().isEmpty());}

}
