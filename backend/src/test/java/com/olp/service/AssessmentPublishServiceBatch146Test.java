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
class AssessmentPublishServiceBatch146Test {

    final QuizRepository quizzes=mock(QuizRepository.class);final QuizAttemptAnswerRepository answers=mock(QuizAttemptAnswerRepository.class);final AssignmentRepository assignments=mock(AssignmentRepository.class);final AssignmentSubmissionRepository submissions=mock(AssignmentSubmissionRepository.class);final ApplicationEventPublisher events=mock(ApplicationEventPublisher.class);
    final AssessmentPublishService service=new AssessmentPublishService(quizzes,mock(QuizAttemptRepository.class),answers,assignments,submissions,mock(ExamRepository.class),mock(ExamAttemptRepository.class),mock(CourseInstructorRepository.class),mock(UserRepository.class),events);
    User admin(){User u=new User();u.setId(1);u.setRole("admin");u.setAccountStatus("active");return u;}
    Course course(){Course c=new Course();c.setId(2);return c;}
    @Test void ungradedAssignmentCannotPublishWithoutConfirmation(){Assignment a=new Assignment();a.setCourse(course());when(assignments.findById(3)).thenReturn(Optional.of(a));when(submissions.countUngradedByAssignmentId(3)).thenReturn(2L);assertTrue(assertThrows(IllegalStateException.class,()->service.publishResults(admin(),AssessmentType.ASSIGNMENT,3,new PublishAssessmentResultsRequest(false,true))).getMessage().contains("2 ungraded submissions"));verify(assignments,never()).save(any());verifyNoInteractions(events);}
    @Test void ungradedQuizCannotPublishWithoutConfirmation(){Quiz q=new Quiz();q.setCourse(course());when(quizzes.findById(3)).thenReturn(Optional.of(q));when(answers.countPendingDescriptiveByQuizId(3)).thenReturn(1L);assertTrue(assertThrows(IllegalStateException.class,()->service.publishResults(admin(),AssessmentType.QUIZ,3,new PublishAssessmentResultsRequest(false,true))).getMessage().contains("1 ungraded submissions"));verify(quizzes,never()).save(any());verifyNoInteractions(events);}
    @Test void confirmedAssignmentPublicationSendsEvent(){Assignment a=new Assignment();a.setId(3);a.setTitle("Exercise");a.setCourse(course());when(assignments.findById(3)).thenReturn(Optional.of(a));when(submissions.countUngradedByAssignmentId(3)).thenReturn(1L);when(submissions.findByAssignmentId(3)).thenReturn(List.of());service.publishResults(admin(),AssessmentType.ASSIGNMENT,3,new PublishAssessmentResultsRequest(true,true));assertEquals(Boolean.TRUE,a.getResultsPublished());verify(assignments).save(a);verify(events).publishEvent(any(com.olp.event.AssessmentResultsPublishedEvent.class));}

}
