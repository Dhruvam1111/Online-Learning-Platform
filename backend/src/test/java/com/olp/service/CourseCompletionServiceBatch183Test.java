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
class CourseCompletionServiceBatch183Test {

    final CourseRepository courses=mock(CourseRepository.class);final CertificateRepository certificates=mock(CertificateRepository.class);final CourseCompletionService service=new CourseCompletionService(courses,mock(UserRepository.class),mock(CourseCompletionCriteriaRepository.class),certificates,mock(EnrollmentRepository.class),mock(LessonRepository.class),mock(LessonProgressRepository.class),mock(LectureRepository.class),mock(LectureProgressRepository.class),mock(QuizRepository.class),mock(QuizAttemptRepository.class),mock(CourseInstructorRepository.class),mock(CourseAuditService.class));
    @Test void nullCourseIdCannotRetrieveCriteria(){assertEquals("Course ID cannot be null",assertThrows(IllegalArgumentException.class,()->service.getCompletionCriteria(null,null)).getMessage());verifyNoInteractions(courses,certificates);}
    @Test void nullStudentCannotBeEvaluated(){assertEquals("Student is not authenticated",assertThrows(InvalidCredentialsException.class,()->service.evaluate(null,new Course())).getMessage());verifyNoInteractions(courses,certificates);}

}
