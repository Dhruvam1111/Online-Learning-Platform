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
class CourseCompletionServiceBatch192Test {

    final CourseRepository courses=mock(CourseRepository.class);final CertificateRepository certs=mock(CertificateRepository.class);final CourseInstructorRepository associations=mock(CourseInstructorRepository.class);
    CourseCompletionService service(CertificateRepository repo){return new CourseCompletionService(courses,mock(UserRepository.class),mock(CourseCompletionCriteriaRepository.class),repo,mock(EnrollmentRepository.class),mock(LessonRepository.class),mock(LessonProgressRepository.class),mock(LectureRepository.class),mock(LectureProgressRepository.class),mock(QuizRepository.class),mock(QuizAttemptRepository.class),associations,mock(CourseAuditService.class));}
    User admin(){User u=new User();u.setId(191);u.setRole("admin");u.setAccountStatus("active");return u;}
    Course course(){Course c=new Course();c.setId(192);when(courses.findById(192)).thenReturn(Optional.of(c));return c;}
    @Test void noAccessibleCoursesReturnsEmptyPageAndList(){assertTrue(service(certs).getIssuedCertificates(admin(),null,null,null,0,10).getContent().isEmpty());assertTrue(service(certs).getIssuedCertificatesList(admin(),null,null,null).isEmpty());verifyNoInteractions(certs);}
    @Test void missingCertificateRepositoryReturnsEmptyList(){course();assertTrue(service(null).getIssuedCertificatesList(admin(),192,null,null).isEmpty());}
    @Test void reversedDateRangeIsRejectedInBothListingMethods(){course();var s=service(certs);assertEquals("Start date must be before or equal to end date",assertThrows(IllegalArgumentException.class,()->s.getIssuedCertificatesList(admin(),192,"2026-02-01","2026-01-01")).getMessage());assertThrows(IllegalArgumentException.class,()->s.getIssuedCertificates(admin(),192,"2026-02-01","2026-01-01",0,10));verifyNoInteractions(certs);}

}
