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
class ReportedQuestionReviewServiceBatch103Test {

    final ReportedQuestionRepository reports=mock(ReportedQuestionRepository.class);
    final CourseRepository courses=mock(CourseRepository.class);
    final CourseInstructorRepository associations=mock(CourseInstructorRepository.class);
    final ReportedQuestionReviewService service=new ReportedQuestionReviewService(reports,mock(StudentQuestionReportRepository.class),mock(QuestionRepository.class),mock(ExamRepository.class),mock(QuizRepository.class),mock(ExamAttemptRepository.class),mock(QuizAttemptRepository.class),courses,associations,mock(UserRepository.class),mock(ApplicationEventPublisher.class));
    User instructor(int id){User u=new User();u.setId(id);u.setRole("instructor");return u;}
    @Test void unrelatedInstructorCannotViewOrReviewReport(){Course c=new Course();c.setId(4);c.setInstructor(instructor(2));ReportedQuestion rq=new ReportedQuestion();rq.setCourse(c);when(reports.findById(9)).thenReturn(Optional.of(rq));User u=instructor(1);assertThrows(AccessDeniedException.class,()->service.getReportDetails(u,9));assertThrows(AccessDeniedException.class,()->service.getAffectedAttemptsCount(u,9));ReportedQuestionReviewRequest r=new ReportedQuestionReviewRequest(ReportedQuestionReviewAction.DISMISS,"Reviewed evidence");assertThrows(AccessDeniedException.class,()->service.reviewReportedQuestion(u,9,r));verify(reports,never()).save(any());}
    @Test void allowedCourseMissingFromAccessibleListReturnsEmpty(){User u=instructor(1);Course c=new Course();c.setId(4);c.setInstructor(u);Course other=new Course();other.setId(5);when(courses.findById(4)).thenReturn(Optional.of(c));when(courses.findByInstructorId(1)).thenReturn(List.of(other));assertTrue(service.getReportedQuestions(u,4,null,null,null).isEmpty());verifyNoInteractions(reports);}
    @Test void nameFallbackCannotResolveUnknownIdentity(){Authentication a=mock(Authentication.class);when(a.getPrincipal()).thenReturn(42);when(a.getName()).thenReturn("unknown@example.test");assertThrows(InvalidCredentialsException.class,()->service.resolveUser(a));}

}
