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
class AssignmentServiceBatch164Test {

    final AssignmentRepository assignments=mock(AssignmentRepository.class);final AssignmentSubmissionRepository submissions=mock(AssignmentSubmissionRepository.class);final AssignmentService service=new AssignmentService(assignments,submissions,mock(CourseRepository.class),mock(CourseModuleRepository.class),mock(LessonRepository.class),mock(CourseInstructorRepository.class),mock(EnrollmentRepository.class),mock(UserRepository.class),mock(ApplicationEventPublisher.class));
    final User admin=new User();final Assignment assignment=new Assignment();final AssignmentSubmission submission=new AssignmentSubmission();
    void setup(){admin.setId(1);admin.setRole("admin");admin.setAccountStatus("active");Course c=new Course();c.setId(2);assignment.setId(3);assignment.setCourse(c);assignment.setMaxMarks(java.math.BigDecimal.TEN);submission.setAssignment(assignment);when(assignments.findById(3)).thenReturn(Optional.of(assignment));when(submissions.findById(4)).thenReturn(Optional.of(submission));}
    @Test void updateRejectsPenaltyAboveOneHundred(){setup();AssignmentUpdateRequest r=new AssignmentUpdateRequest();r.setLatePenaltyPercentage(new java.math.BigDecimal("100.01"));assertEquals("Late penalty percentage must be between 0 and 100",assertThrows(IllegalArgumentException.class,()->service.updateAssignment(admin,3,r)).getMessage());verify(assignments,never()).save(any());}
    @Test void nullGradeRejectedBeforePersisting(){setup();assertEquals("Awarded marks cannot be negative",assertThrows(IllegalArgumentException.class,()->service.gradeSubmission(admin,4,null,"feedback")).getMessage());verify(submissions,never()).save(any());}
    @Test void publishedAssignmentCannotBeRegraded(){setup();assignment.setResultsPublished(true);assertThrows(IllegalStateException.class,()->service.gradeSubmission(admin,4,java.math.BigDecimal.ONE,"feedback"));verify(submissions,never()).save(any());}

}
