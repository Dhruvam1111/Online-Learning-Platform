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
class CourseCompletionServiceBatch138Test {

    final CourseRepository courses=mock(CourseRepository.class);
    final CertificateRepository certificates=mock(CertificateRepository.class);
    final CourseCompletionService service=new CourseCompletionService(courses,mock(UserRepository.class),mock(CourseCompletionCriteriaRepository.class),certificates,mock(EnrollmentRepository.class),mock(LessonRepository.class),mock(LessonProgressRepository.class),mock(LectureRepository.class),mock(LectureProgressRepository.class),mock(QuizRepository.class),mock(QuizAttemptRepository.class),null,null);
    @Test void missingInstructorRejectsCriteriaConfiguration(){assertEquals("User is not authenticated",assertThrows(InvalidCredentialsException.class,()->service.configureCompletionCriteria(null,1,new CourseCompletionCriteriaRequest())).getMessage());verifyNoInteractions(courses);}
    @Test void deletedCourseCannotBeEvaluated(){Course c=new Course();c.setId(2);c.setDeleted(true);User u=new User();u.setId(1);assertEquals("Course not found with id: 2",assertThrows(ResourceNotFoundException.class,()->service.evaluate(u,c)).getMessage());verifyNoInteractions(certificates);}
    @Test void nullIdRejectedBeforeCertificateLookup(){assertEquals("Student ID and Course ID cannot be null",assertThrows(IllegalArgumentException.class,()->service.issueCertificate((Integer)null,2)).getMessage());verifyNoInteractions(courses,certificates);}
    @Test void nullCourseRejectedForEvaluation(){assertEquals("Course cannot be null",assertThrows(IllegalArgumentException.class,()->service.evaluate(new User(),(Course)null)).getMessage());verifyNoInteractions(certificates);}

}
