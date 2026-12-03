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
class CourseCompletionServiceBatch135Test {

    final CertificateRepository certificates=mock(CertificateRepository.class);
    final EnrollmentRepository enrollment=mock(EnrollmentRepository.class);
    final CourseCompletionService service=new CourseCompletionService(mock(CourseRepository.class),mock(UserRepository.class),mock(CourseCompletionCriteriaRepository.class),certificates,enrollment,mock(LessonRepository.class),mock(LessonProgressRepository.class),mock(LectureRepository.class),mock(LectureProgressRepository.class),mock(QuizRepository.class),mock(QuizAttemptRepository.class),null,null);
    @Test void existingCertificateIsMatchedToCorrectStudent(){User student=new User();student.setId(1);User other=new User();other.setId(2);Course c=new Course();c.setId(3);Certificate missingStudent=new Certificate();Certificate unrelated=new Certificate(c,other,"OTHER");Certificate matching=new Certificate(c,student,"MATCHING");matching.setId(4);when(certificates.findByCourseId(3)).thenReturn(List.of(missingStudent,unrelated,matching));var result=service.evaluate(student,c);assertTrue(result.isCertificateIssued());assertEquals(4,result.getCertificateId());assertEquals("MATCHING",result.getCertificateCode());assertFalse(result.isEligible());verify(enrollment).existsByStudentIdAndCourseId(1,3);}

}
