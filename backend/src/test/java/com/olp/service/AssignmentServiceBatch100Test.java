package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.service.*;
import com.olp.exception.*;
import com.olp.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.context.ApplicationEventPublisher;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class AssignmentServiceBatch100Test {

    final AssignmentRepository assignments=mock(AssignmentRepository.class);
    final AssignmentSubmissionRepository submissions=mock(AssignmentSubmissionRepository.class);
    final EnrollmentRepository enrollments=mock(EnrollmentRepository.class);
    final AssignmentService service=new AssignmentService(assignments,submissions,mock(CourseRepository.class),mock(CourseModuleRepository.class),mock(LessonRepository.class),mock(CourseInstructorRepository.class),enrollments,mock(UserRepository.class),mock(ApplicationEventPublisher.class));
    @Test void existingSubmissionIsUpdatedAndReturnedToPending(){User u=new User();u.setId(7);u.setRole("student");Course c=new Course();c.setId(2);Assignment a=new Assignment();a.setId(5);a.setCourse(c);a.setSubmissionType("BOTH");a.setDeadline(LocalDateTime.of(2031,1,1,0,0));service.setClock(Clock.fixed(Instant.parse("2030-01-01T00:00:00Z"),ZoneOffset.UTC));AssignmentSubmission existing=new AssignmentSubmission();existing.setAssignment(a);existing.setStudent(u);existing.setGradingStatus("GRADED");when(assignments.findById(5)).thenReturn(Optional.of(a));when(enrollments.existsByStudentIdAndCourseId(7,2)).thenReturn(true);when(submissions.findByAssignmentIdAndStudentId(5,7)).thenReturn(Optional.of(existing));when(submissions.save(existing)).thenReturn(existing);AssignmentSubmissionRequest r=new AssignmentSubmissionRequest("text",null," ",null,"  revised answer  ");service.submitAssignment(u,5,r);assertEquals("TEXT",existing.getSubmissionType());assertEquals("revised answer",existing.getTextContent());assertNull(existing.getFileName());assertEquals("PENDING",existing.getGradingStatus());assertEquals(Boolean.FALSE,existing.getIsLate());verify(submissions).save(existing);}
    @Test void nullAndWrongRoleCannotCreateAssignment(){User u=new User();u.setRole("student");assertThrows(InvalidCredentialsException.class,()->service.createAssignment(null,null));assertThrows(AccessDeniedException.class,()->service.createAssignment(u,null));}
    @Test void nullStudentCannotSubmitAssignment(){assertThrows(InvalidCredentialsException.class,()->service.submitAssignment(null,5,null));verifyNoInteractions(assignments);}
    @Test void normalizersUseDefaultsForBlankValues(){assertEquals("FILE",ReflectionTestUtils.invokeMethod(service,"normalizeSubmissionType"," "));assertEquals("REJECT",ReflectionTestUtils.invokeMethod(service,"normalizeLatePolicy"," "));assertEquals("PUBLISHED",ReflectionTestUtils.invokeMethod(service,"normalizeStatus"," "));assertThrows(IllegalArgumentException.class,()->ReflectionTestUtils.invokeMethod(service,"normalizeStatus","unknown"));}
    @Test void rejectsNonUserNonStringPrincipal(){Authentication a=mock(Authentication.class);when(a.getPrincipal()).thenReturn(42);assertThrows(InvalidCredentialsException.class,()->service.resolveUser(a));}

}
