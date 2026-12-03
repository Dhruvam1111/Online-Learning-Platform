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
class CourseCompletionServiceBatch150Test {

    final CourseCompletionCriteriaRepository criteriaRepo=mock(CourseCompletionCriteriaRepository.class);
    final CertificateRepository certs=mock(CertificateRepository.class);
    final EnrollmentRepository enrollments=mock(EnrollmentRepository.class);
    final QuizRepository quizzes=mock(QuizRepository.class);
    final QuizAttemptRepository attempts=mock(QuizAttemptRepository.class);
    final CourseCompletionService service=new CourseCompletionService(mock(CourseRepository.class),mock(UserRepository.class),criteriaRepo,certs,enrollments,null,null,null,null,quizzes,attempts,null,null);
    final User student=new User(); final Course course=new Course();
    void setup(){student.setId(7);student.setName("Learner");course.setId(8);course.setTitle("Networks");when(enrollments.existsByStudentIdAndCourseId(7,8)).thenReturn(true);}
    @Test void existingCertificateIsReturnedInsteadOfCreatingDuplicate(){setup();Certificate other=new Certificate(course,new User(),"OTHER");Certificate own=new Certificate(course,student,"EXISTING-7");when(certs.findByCourseId(8)).thenReturn(List.of(other,own));assertEquals("EXISTING-7",service.issueCertificate(student,course).getCertificateCode());verify(certs,never()).save(any());}
    @Test void duplicateQuizIdKeepsFirstTitleForMandatoryFailure(){setup();CourseCompletionCriteria criteria=new CourseCompletionCriteria(course);criteria.setMandatoryQuizIdList(List.of(10));when(criteriaRepo.findByCourseId(8)).thenReturn(Optional.of(criteria));Quiz first=new Quiz();first.setId(10);first.setTitle("First quiz");first.setPassingMarks(java.math.BigDecimal.ONE);Quiz second=new Quiz();second.setId(10);second.setTitle("Second quiz");second.setPassingMarks(java.math.BigDecimal.ONE);when(quizzes.findByCourseIdAndStatusOrderByCreatedAtDesc(8,QuizStatus.PUBLISHED)).thenReturn(List.of(first,second));var result=service.evaluate(student,course);assertFalse(result.isEligible());assertEquals(List.of(10),result.getMissingMandatoryQuizIds());assertEquals(List.of("First quiz"),result.getMissingMandatoryQuizTitles());}

}
