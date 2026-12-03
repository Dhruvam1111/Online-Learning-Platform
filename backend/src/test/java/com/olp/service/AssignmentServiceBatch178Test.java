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
class AssignmentServiceBatch178Test {

    final AssignmentService service=new AssignmentService(mock(AssignmentRepository.class),mock(AssignmentSubmissionRepository.class),mock(CourseRepository.class),mock(CourseModuleRepository.class),mock(LessonRepository.class),mock(CourseInstructorRepository.class),mock(EnrollmentRepository.class),mock(UserRepository.class),mock(ApplicationEventPublisher.class));
    @Test void assignmentMappingPreservesModuleAndLessonIds(){Assignment a=new Assignment();Course c=new Course();c.setId(72);a.setCourse(c);CourseModule m=new CourseModule();m.setId(73);a.setModule(m);Lesson l=new Lesson();l.setId(74);a.setLesson(l);var result=service.mapToAssignmentResponse(a);assertEquals(72,result.getCourseId());assertEquals(73,result.getModuleId());assertEquals(74,result.getLessonId());}
    AssignmentSubmission submission(){Assignment a=new Assignment();a.setId(72);a.setResultsPublished(false);a.setResultsWithheld(false);User u=new User();u.setId(73);AssignmentSubmission s=new AssignmentSubmission();s.setAssignment(a);s.setStudent(u);s.setAwardedMarks(java.math.BigDecimal.TEN);s.setAppliedPenaltyPercentage(null);s.setFeedback("Well done");return s;}
    @Test void individuallyPublishedSubmissionRetainsMarksWithoutPenalty(){AssignmentSubmission s=submission();s.setIsPublished(true);var r=service.mapToSubmissionResponseForStudent(s);assertEquals(java.math.BigDecimal.TEN,r.getEffectiveMarks());assertEquals("Well done",r.getFeedback());}
    @Test void withheldAssignmentHidesIndividuallyPublishedMarks(){AssignmentSubmission s=submission();s.setIsPublished(true);s.getAssignment().setResultsWithheld(true);var r=service.mapToSubmissionResponseForStudent(s);assertNull(r.getAwardedMarks());assertNull(r.getEffectiveMarks());assertNull(r.getFeedback());}

}
