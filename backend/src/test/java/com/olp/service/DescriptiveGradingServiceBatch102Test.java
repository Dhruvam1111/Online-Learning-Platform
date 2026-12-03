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
class DescriptiveGradingServiceBatch102Test {

    final QuizAttemptAnswerRepository answers=mock(QuizAttemptAnswerRepository.class);
    final QuizRepository quizzes=mock(QuizRepository.class);
    final CourseRepository courses=mock(CourseRepository.class);
    final DescriptiveGradingService service=new DescriptiveGradingService(answers,mock(QuizAttemptRepository.class),quizzes,courses,mock(CourseInstructorRepository.class),mock(UserRepository.class));
    User admin(){User u=new User();u.setId(1);u.setRole("admin");return u;}
    @Test void emptyCourseScopeReturnsEmptyQueue(){assertTrue(service.getGradingQueue(admin(),null,null,null).isEmpty());verifyNoInteractions(answers);}
    @Test void foreignQuizCannotEnterQueue(){Course c=new Course();c.setId(2);when(courses.findById(2)).thenReturn(Optional.of(c));Quiz q=new Quiz();Course other=new Course();other.setId(3);q.setCourse(other);when(quizzes.findByIdWithDetails(5)).thenReturn(Optional.of(q));assertThrows(AccessDeniedException.class,()->service.getGradingQueue(admin(),2,5,null));verifyNoInteractions(answers);}
    @Test void nullGradingInputsRejected(){User a=admin();assertThrows(IllegalArgumentException.class,()->service.gradeSubmission(a,null,new GradeSubmissionRequest()));assertThrows(IllegalArgumentException.class,()->service.gradeSubmission(a,7,null));assertThrows(IllegalArgumentException.class,()->service.publishQuizResults(a,null));assertThrows(IllegalArgumentException.class,()->service.publishAttemptResults(a,null));}
    @Test void feedbackRequiresIdAndRequest(){User a=admin();assertThrows(IllegalArgumentException.class,()->service.addOrUpdateAnswerFeedback(a,null,null));assertThrows(IllegalArgumentException.class,()->service.addOrUpdateAnswerFeedback(a,1,null));assertThrows(IllegalArgumentException.class,()->service.addOrUpdateSubmissionFeedback(a,null,null));assertThrows(IllegalArgumentException.class,()->service.addOrUpdateSubmissionFeedback(a,1,null));}
    @Test void corruptedAnswerCannotBePublished(){QuizAttemptAnswer ans=new QuizAttemptAnswer();when(answers.findByIdWithDetails(9)).thenReturn(Optional.of(ans));assertThrows(IllegalStateException.class,()->service.publishAnswerResult(admin(),9));verify(answers,never()).save(any());}
    @Test void explicitEvaluationStatusAndIdentity(){assertEquals(EvaluationStatus.PUBLISHED,ReflectionTestUtils.invokeMethod(service,"parseEvaluationStatus","published"));Authentication auth=mock(Authentication.class);User u=admin();when(auth.getPrincipal()).thenReturn(u);assertSame(u,service.resolveUser(auth));}

}
