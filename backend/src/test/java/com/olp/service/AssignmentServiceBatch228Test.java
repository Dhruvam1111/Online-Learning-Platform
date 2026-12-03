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
class AssignmentServiceBatch228Test {

    final AssignmentRepository assignments=mock(AssignmentRepository.class);final AssignmentSubmissionRepository submissions=mock(AssignmentSubmissionRepository.class);final EnrollmentRepository enrollments=mock(EnrollmentRepository.class);final AssignmentService service=new AssignmentService(assignments,submissions,mock(CourseRepository.class),mock(CourseModuleRepository.class),mock(LessonRepository.class),mock(CourseInstructorRepository.class),enrollments,mock(UserRepository.class),mock(ApplicationEventPublisher.class));final Assignment a=new Assignment();final User student=new User();
    void setup(){student.setId(228);student.setRole("student");student.setAccountStatus("active");Course c=new Course();c.setId(229);a.setId(230);a.setCourse(c);a.setSubmissionType("BOTH");a.setDeadline(LocalDateTime.of(2030,1,1,0,0));service.setClock(Clock.fixed(Instant.parse("2029-01-01T00:00:00Z"),ZoneOffset.UTC));when(assignments.findById(230)).thenReturn(Optional.of(a));when(enrollments.existsByStudentIdAndCourseId(228,229)).thenReturn(true);when(submissions.save(any(AssignmentSubmission.class))).thenAnswer(i->i.getArgument(0));}
    @Test void bothModeAcceptsFileWithoutTextAndDefaultsType(){setup();var result=service.submitAssignment(student,230,new AssignmentSubmissionRequest(null,"/files/test.pdf","test.pdf",null,null));assertEquals("FILE",result.getSubmissionType());assertEquals("/files/test.pdf",result.getFileUrl());}
    @Test void bothModeRejectsWhitespaceOnlyFileAndText(){setup();assertThrows(IllegalArgumentException.class,()->service.submitAssignment(student,230,new AssignmentSubmissionRequest("BOTH","  ",null,null,"  ")));verify(submissions,never()).save(any());}

}
