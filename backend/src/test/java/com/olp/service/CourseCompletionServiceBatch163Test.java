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
class CourseCompletionServiceBatch163Test {

    final CourseRepository courses=mock(CourseRepository.class);final UserRepository users=mock(UserRepository.class);final CourseCompletionCriteriaRepository criteria=mock(CourseCompletionCriteriaRepository.class);final CertificateRepository certificates=mock(CertificateRepository.class);final CourseAuditService audit=mock(CourseAuditService.class);final CourseInstructorRepository associations=mock(CourseInstructorRepository.class);
    final CourseCompletionService service=new CourseCompletionService(courses,users,criteria,certificates,mock(EnrollmentRepository.class),mock(LessonRepository.class),mock(LessonProgressRepository.class),mock(LectureRepository.class),mock(LectureProgressRepository.class),mock(QuizRepository.class),mock(QuizAttemptRepository.class),associations,audit);
    final User owner=new User();final Course course=new Course();
    void setup(){owner.setId(1);owner.setRole("instructor");owner.setAccountStatus("active");course.setId(2);course.setInstructor(owner);when(courses.findById(2)).thenReturn(Optional.of(course));}
    @Test void updateExistingCriteriaAuditsPreviousAndNewPercentage(){setup();CourseCompletionCriteria c=new CourseCompletionCriteria(course);c.setId(3);c.setMinLessonCompletionPercentage(new java.math.BigDecimal("75"));when(criteria.findByCourseId(2)).thenReturn(Optional.of(c));when(criteria.save(c)).thenReturn(c);CourseCompletionCriteriaRequest req=new CourseCompletionCriteriaRequest();req.setMinLessonCompletionPercentage(new java.math.BigDecimal("90"));service.configureCompletionCriteria(owner,2,req);assertEquals(0,new java.math.BigDecimal("90").compareTo(c.getMinLessonCompletionPercentage()));verify(audit).recordAudit(eq(course),eq(owner),eq("COURSE_COMPLETION_CRITERIA_UPDATE"),eq("completion_criteria"),argThat((Map<String,?> m)->new java.math.BigDecimal("75").equals(m.get("minLessonCompletionPercentage"))),argThat((Map<String,?> m)->new java.math.BigDecimal("90").equals(m.get("minLessonCompletionPercentage"))));}
    @Test void evaluationByIdUsesLoadedStudentAndCourse(){setup();when(users.findById(1)).thenReturn(Optional.of(owner));var result=service.evaluate(1,2);assertFalse(result.isEligible());assertEquals(2,result.getCourseId());assertEquals(1,result.getStudentId());}
    @Test void associatedCourseIncludedInCertificateList(){setup();CourseInstructor ci=new CourseInstructor();ci.setCourse(course);when(associations.findByInstructorId(1)).thenReturn(Arrays.asList(null,new CourseInstructor(),ci));when(certificates.findIssuedCertificatesList(eq(Set.of(2)),isNull(),isNull())).thenReturn(List.of());assertTrue(service.getIssuedCertificatesList(owner,null,null,null).isEmpty());verify(certificates).findIssuedCertificatesList(eq(Set.of(2)),isNull(),isNull());}

}
