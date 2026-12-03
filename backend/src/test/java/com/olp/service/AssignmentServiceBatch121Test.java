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
class AssignmentServiceBatch121Test {

    final AssignmentRepository assignments=mock(AssignmentRepository.class);
    final AssignmentSubmissionRepository submissions=mock(AssignmentSubmissionRepository.class);
    final CourseRepository courses=mock(CourseRepository.class);
    final CourseModuleRepository modules=mock(CourseModuleRepository.class);
    final AssignmentService service=new AssignmentService(assignments,submissions,courses,modules,mock(LessonRepository.class),mock(CourseInstructorRepository.class),mock(EnrollmentRepository.class),mock(UserRepository.class),mock(ApplicationEventPublisher.class));
    User user(String role){User u=new User();u.setId(1);u.setRole(role);u.setAccountStatus("active");return u;}
    AssignmentCreateRequest request(){AssignmentCreateRequest r=new AssignmentCreateRequest();r.setCourseId(2);r.setTitle("Assignment");r.setDeadline(LocalDateTime.of(2030,1,1,10,0));return r;}
    @Test void missingCourseCannotCreateAssignment(){assertEquals("Course not found: 2",assertThrows(ResourceNotFoundException.class,()->service.createAssignment(user("admin"),request())).getMessage());verifyNoInteractions(assignments);}
    @Test void missingModuleCannotCreateAssignment(){Course c=new Course();c.setId(2);when(courses.findById(2)).thenReturn(Optional.of(c));AssignmentCreateRequest r=request();r.setModuleId(3);assertEquals("Module not found: 3",assertThrows(ResourceNotFoundException.class,()->service.createAssignment(user("admin"),r)).getMessage());verifyNoInteractions(assignments);}
    @Test void missingAssignmentCannotBeUpdated(){assertEquals("Assignment not found with id: 9",assertThrows(ResourceNotFoundException.class,()->service.updateAssignment(user("admin"),9,null)).getMessage());}
    @Test void missingAssignmentCannotBeSubmitted(){assertEquals("Assignment not found with id: 9",assertThrows(ResourceNotFoundException.class,()->service.submitAssignment(user("student"),9,null)).getMessage());verifyNoInteractions(submissions);}
    @Test void missingPersonalSubmissionIsReported(){assertEquals("No submission found for assignment id: 9",assertThrows(ResourceNotFoundException.class,()->service.getMySubmission(user("student"),9)).getMessage());}
    @Test void missingAssignmentCannotListSubmissions(){assertEquals("Assignment not found with id: 9",assertThrows(ResourceNotFoundException.class,()->service.getAssignmentSubmissions(user("admin"),9)).getMessage());verifyNoInteractions(submissions);}
    @Test void missingSubmissionCannotBeGraded(){assertEquals("Submission not found with id: 9",assertThrows(ResourceNotFoundException.class,()->service.gradeSubmission(user("admin"),9,java.math.BigDecimal.ONE,"feedback")).getMessage());verify(submissions,never()).save(any());}
    @Test void missingCourseCannotAuthorizeInstructor(){assertEquals("Course not found: 9",assertThrows(ResourceNotFoundException.class,()->service.verifyCourseAssociation(9,user("instructor"))).getMessage());}

}
