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
class CourseCompletionServiceBatch171Test {

    final CourseRepository courses=mock(CourseRepository.class);final CourseCompletionCriteriaRepository criteria=mock(CourseCompletionCriteriaRepository.class);final UserRepository users=mock(UserRepository.class);
    final CourseCompletionService service=new CourseCompletionService(courses,users,criteria,null,mock(EnrollmentRepository.class),mock(LessonRepository.class),mock(LessonProgressRepository.class),mock(LectureRepository.class),mock(LectureProgressRepository.class),mock(QuizRepository.class),mock(QuizAttemptRepository.class),null,null);
    User admin(){User u=new User();u.setId(31);u.setRole("admin");return u;}
    @Test void configurationRequiresCourseAndRequest(){User u=admin();assertEquals("Course ID cannot be null",assertThrows(IllegalArgumentException.class,()->service.configureCompletionCriteria(u,null,new CourseCompletionCriteriaRequest())).getMessage());assertEquals("Completion criteria request cannot be null",assertThrows(IllegalArgumentException.class,()->service.configureCompletionCriteria(u,32,null)).getMessage());verifyNoInteractions(courses,criteria);}
    @Test void deletedCourseCannotBeConfiguredOrRead(){Course c=new Course();c.setId(32);c.setDeleted(true);when(courses.findById(32)).thenReturn(Optional.of(c));assertEquals("Course not found with id: 32",assertThrows(ResourceNotFoundException.class,()->service.configureCompletionCriteria(admin(),32,new CourseCompletionCriteriaRequest())).getMessage());assertEquals("Course not found with id: 32",assertThrows(ResourceNotFoundException.class,()->service.getCompletionCriteria(32,admin())).getMessage());verifyNoInteractions(criteria);}
    @Test void missingCertificateRepositoryCannotVerifyCode(){assertEquals("Certificate not found with code: missing-code",assertThrows(ResourceNotFoundException.class,()->service.verifyCertificate("missing-code")).getMessage());}
    @Test void nullIdentifiersAreRejectedBeforeRepositoryAccess(){assertEquals("Student ID and Course ID cannot be null",assertThrows(IllegalArgumentException.class,()->service.evaluate((Integer)null,32)).getMessage());assertEquals("Student and Course cannot be null",assertThrows(IllegalArgumentException.class,()->service.issueCertificate(admin(),null)).getMessage());verifyNoInteractions(courses,users,criteria);}

}
