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
class AssignmentServiceBatch246Test {

    @Test void absentMarksAndPenaltyUseDefaults(){AssignmentRepository assignments=mock(AssignmentRepository.class);CourseRepository courses=mock(CourseRepository.class);var s=new AssignmentService(assignments,mock(AssignmentSubmissionRepository.class),courses,mock(CourseModuleRepository.class),mock(LessonRepository.class),mock(CourseInstructorRepository.class),mock(EnrollmentRepository.class),mock(UserRepository.class),null);User admin=new User();admin.setId(246);admin.setRole("admin");admin.setAccountStatus("active");Course c=new Course();c.setId(247);when(courses.findById(247)).thenReturn(Optional.of(c));when(assignments.save(any(Assignment.class))).thenAnswer(i->{Assignment a=i.getArgument(0);a.setId(248);return a;});AssignmentCreateRequest req=new AssignmentCreateRequest();req.setCourseId(247);req.setTitle("Routing");req.setDeadline(LocalDateTime.of(2030,1,1,10,0));req.setMaxMarks(null);req.setLatePenaltyPercentage(null);var result=s.createAssignment(admin,req);assertEquals(0,new java.math.BigDecimal("100").compareTo(result.getMaxMarks()));assertEquals(0,java.math.BigDecimal.ZERO.compareTo(result.getLatePenaltyPercentage()));}

}
