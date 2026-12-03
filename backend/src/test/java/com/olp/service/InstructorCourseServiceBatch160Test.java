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
class InstructorCourseServiceBatch160Test {

    final CourseRepository courses=mock(CourseRepository.class);final CourseAuditRepository audits=mock(CourseAuditRepository.class);final CourseSubmissionService submissions=mock(CourseSubmissionService.class);
    final InstructorCourseService service=new InstructorCourseService(courses,mock(UserRepository.class),null,null,null,null,null,null,submissions,null,audits);
    User owner(){User u=new User();u.setId(7);u.setRole("instructor");u.setAccountStatus("active");return u;}
    @Test void reviewStatusDelegatesToConfiguredSubmissionService(){User u=owner();CourseReviewStatusResponse expected=mock(CourseReviewStatusResponse.class);when(submissions.getReviewStatus(u,2)).thenReturn(expected);assertSame(expected,service.getCourseReviewStatus(u,2));verify(submissions).getReviewStatus(u,2);}
    @Test void resubmissionDelegatesToConfiguredSubmissionService(){User u=owner();CourseSubmissionRequest request=new CourseSubmissionRequest();CourseSubmissionResponse expected=mock(CourseSubmissionResponse.class);when(submissions.resubmitCourse(u,2,request)).thenReturn(expected);assertSame(expected,service.resubmitCourse(u,2,request));verify(submissions).resubmitCourse(u,2,request);}
    @Test void auditRepositoryFallbackMapsCourseAndAction(){User u=owner();Course c=new Course();c.setId(2);c.setInstructor(u);when(courses.findById(2)).thenReturn(Optional.of(c));CourseAudit a=new CourseAudit();a.setCourse(c);a.setActionType("COURSE_UNPUBLISH");when(audits.findByCourseIdOrderByCreatedAtDesc(2)).thenReturn(List.of(a));var result=service.getCourseAudits(u,2);assertEquals(1,result.size());assertEquals(2,result.get(0).getCourseId());assertEquals("COURSE_UNPUBLISH",result.get(0).getActionType());}

}
