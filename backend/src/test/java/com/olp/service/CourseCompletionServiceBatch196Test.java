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
class CourseCompletionServiceBatch196Test {

    final CourseRepository courses=mock(CourseRepository.class); final UserRepository users=mock(UserRepository.class); final CourseCompletionCriteriaRepository criteriaRepo=mock(CourseCompletionCriteriaRepository.class); final CertificateRepository certs=mock(CertificateRepository.class); final EnrollmentRepository enroll=mock(EnrollmentRepository.class); final LessonRepository lessons=mock(LessonRepository.class); final LessonProgressRepository progress=mock(LessonProgressRepository.class); final LectureRepository lectures=mock(LectureRepository.class); final LectureProgressRepository lectureProgress=mock(LectureProgressRepository.class); final QuizRepository quizzes=mock(QuizRepository.class); final CourseAuditService audit=mock(CourseAuditService.class);
    final CourseCompletionService s=new CourseCompletionService(courses,users,criteriaRepo,certs,enroll,lessons,progress,lectures,lectureProgress,quizzes,mock(QuizAttemptRepository.class),mock(CourseInstructorRepository.class),audit);
    final User student=new User(); final Course c=new Course(); final CourseCompletionCriteria criteria=new CourseCompletionCriteria(c);
    void setup(){student.setId(196);student.setName("Student");student.setRole("student");c.setId(197);c.setTitle("Networks");when(courses.findById(197)).thenReturn(Optional.of(c));when(users.findById(196)).thenReturn(Optional.of(student));when(enroll.existsByStudentIdAndCourseId(196,197)).thenReturn(true);when(criteriaRepo.findByCourseId(197)).thenReturn(Optional.of(criteria));when(certs.save(any(Certificate.class))).thenAnswer(i->i.getArgument(0));}
    @Test void mixedLessonAndLectureCompletionCountsAndMandatoryTitles(){setup();Lesson l=new Lesson();l.setId(198);l.setTitle("Routing");Lecture lc=new Lecture();lc.setId(199);lc.setTitle("Transport");criteria.setMandatoryLessonIdList(List.of(198,199));when(lessons.findByCourseId(197)).thenReturn(List.of(l));when(lectures.findByCourseIdOrderByOrderIndexAsc(197)).thenReturn(List.of(lc));when(progress.countCompletedByStudentIdAndLessonIds(eq(196),eq(Set.of(198)))).thenReturn(1L);when(lectureProgress.countCompletedByStudentIdAndLectureIds(eq(196),eq(Set.of(199)))).thenReturn(0L);when(progress.findCompletedLessonIdsByStudentId(196,Set.of(198))).thenReturn(List.of(198));var result=s.getStudentCompletionStatus(student,197);assertEquals(2,result.getTotalLessons());assertEquals(1,result.getCompletedLessons());assertEquals(50.0,result.getLessonCompletionPercentage(),0.01);assertEquals(List.of("Transport"),result.getMissingMandatoryLessonTitles());assertFalse(result.isEligible());}
    @Test void idBasedCertificateIssuanceLocksCriteriaAndReturnsCode(){setup();var result=s.issueCertificate(196,197);assertTrue(result.getCertificateCode().startsWith("OLP-197-196-"));assertTrue(criteria.isLocked());verify(criteriaRepo).save(criteria);verify(certs).save(any(Certificate.class));}
    @Test void administratorCanReadCriteria(){setup();User admin=new User();admin.setId(198);admin.setRole("admin");admin.setAccountStatus("active");assertNotNull(s.getCompletionCriteria(197,admin));}

}
