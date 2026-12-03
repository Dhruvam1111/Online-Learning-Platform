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
class AdminServiceBatch191Test {

    final UserRepository users=mock(UserRepository.class); final CourseRepository courses=mock(CourseRepository.class); final EmailService email=mock(EmailService.class); final AdminAuditService audit=mock(AdminAuditService.class); final CourseInstructorRepository mappings=mock(CourseInstructorRepository.class);
    final AdminService service=new AdminService(users,courses,null,email,audit);
    User instructor(int id){User u=new User();u.setId(id);u.setRole("instructor");u.setAccountStatus("active");u.setName("Instructor "+id);u.setEmail("instructor"+id+"@example.test");return u;}
    Course setup(){User owner=instructor(191), next=instructor(192);Course c=new Course();c.setId(193);c.setTitle("Networks");c.setInstructor(owner);when(users.findById(192)).thenReturn(Optional.of(next));when(courses.findById(193)).thenReturn(Optional.of(c));when(courses.save(c)).thenReturn(c);org.springframework.test.util.ReflectionTestUtils.setField(service,"courseInstructorRepository",mappings);return c;}
    @Test void createdAccountIsAuditedDespiteEmailFailure(){PasswordEncoder encoder=mock(PasswordEncoder.class);org.springframework.test.util.ReflectionTestUtils.setField(service,"passwordEncoder",encoder);when(encoder.encode("test12345")).thenReturn("encoded");when(users.save(any(User.class))).thenAnswer(i->{User u=i.getArgument(0);u.setId(192);return u;});doThrow(new RuntimeException("mail unavailable")).when(email).sendAccountCreatedEmail(anyString(),anyString(),anyString(),anyString());var result=service.createUser(new AdminCreateUserRequest(" Test User "," TEST@example.test ","student","test12345"));assertEquals(192,result.getId());assertEquals("test@example.test",result.getEmail());verify(audit).recordLog("USER_CREATED","USER","192","Test User","Admin created student account (test@example.test)",null,"active");}
    @Test void passwordResetUsesFallbackUrlAndWritesAudit(){User u=instructor(192);when(users.findById(192)).thenReturn(Optional.of(u));JwtUtil jwt=mock(JwtUtil.class);when(jwt.generatePasswordResetToken(192,900000L)).thenReturn("test-token");org.springframework.test.util.ReflectionTestUtils.setField(service,"jwtUtil",jwt);service.setPublicApiUrl(" ");service.triggerPasswordReset(192);verify(email).sendPasswordResetLinkEmail(u.getEmail(),u.getName(),"http://localhost:8080/api/auth/password-reset/confirm?token=test-token",15);verify(audit).recordLog("USER_PASSWORD_RESET_TRIGGERED","USER","192",u.getName(),"Admin triggered password reset email for "+u.getEmail(),null,null);}
    @Test void reassignmentSurvivesBothNotificationFailures(){Course c=setup();doThrow(new RuntimeException("mail unavailable")).when(email).sendCourseInstructorChangeEmail(anyString(),anyString(),anyString(),anyString(),anyString());AssignCourseInstructorRequest req=new AssignCourseInstructorRequest();req.setInstructorId(192);req.setRole("OWNER");service.assignCourseInstructor(193,req);assertEquals(192,c.getInstructor().getId());verify(email,times(2)).sendCourseInstructorChangeEmail(anyString(),anyString(),anyString(),anyString(),anyString());verify(audit).recordLog(eq("COURSE_INSTRUCTOR_ASSIGNED"),eq("COURSE"),eq("193"),eq("Networks"),anyString(),anyString(),anyString());}
    @Test void duplicateCoInstructorDoesNotCreateMapping(){setup();when(mappings.existsByCourseIdAndInstructorId(193,192)).thenReturn(true);AssignCourseInstructorRequest req=new AssignCourseInstructorRequest();req.setInstructorId(192);req.setRole("CO_INSTRUCTOR");assertEquals("Instructor is already assigned to this course",assertThrows(IllegalStateException.class,()->service.assignCourseInstructor(193,req)).getMessage());verify(mappings,never()).save(any());verifyNoInteractions(email,audit);}
    @Test void removalIsAuditedEvenWhenEmailFails(){Course c=setup();User u=instructor(192);CourseInstructor mapping=new CourseInstructor(c,u,CourseInstructorRole.CO_INSTRUCTOR);when(mappings.findByCourseIdAndInstructorId(193,192)).thenReturn(Optional.of(mapping));doThrow(new RuntimeException("mail unavailable")).when(email).sendCourseInstructorChangeEmail(anyString(),anyString(),anyString(),anyString(),anyString());service.removeCourseInstructor(193,192);verify(mappings).delete(mapping);verify(audit).recordLog("COURSE_INSTRUCTOR_REMOVED","COURSE","193","Networks","Removed instructor "+u.getEmail(),"192:"+u.getEmail(),null);}

}
