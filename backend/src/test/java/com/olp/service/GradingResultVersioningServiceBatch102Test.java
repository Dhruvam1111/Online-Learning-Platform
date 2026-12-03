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
class GradingResultVersioningServiceBatch102Test {

    final QuizAttemptAnswerRepository answers=mock(QuizAttemptAnswerRepository.class);
    final QuizAttemptRepository attempts=mock(QuizAttemptRepository.class);
    final GradingResultVersioningService service=new GradingResultVersioningService(mock(GradingResultVersionRepository.class),answers,attempts,mock(CourseRepository.class),mock(CourseInstructorRepository.class),mock(UserRepository.class));
    User admin(){User u=new User();u.setId(1);u.setRole("admin");return u;}
    GradeOverrideRequest request(){GradeOverrideRequest r=new GradeOverrideRequest();r.setJustification("Verified grading correction");return r;}
    QuizAttempt linked(){QuizAttempt a=new QuizAttempt();Quiz q=new Quiz();q.setCourse(new Course());q.setTotalMarks(BigDecimal.TEN);a.setQuiz(q);return a;}
    @Test void corruptedAnswerCannotBeOverridden(){QuizAttemptAnswer a=new QuizAttemptAnswer();when(answers.findByIdWithDetails(4)).thenReturn(Optional.of(a));assertThrows(IllegalStateException.class,()->service.overrideAnswerGrade(admin(),4,request()));verify(answers,never()).save(any());}
    @Test void answerOverrideRequiresMarks(){QuizAttemptAnswer a=new QuizAttemptAnswer();a.setAttempt(linked());when(answers.findByIdWithDetails(4)).thenReturn(Optional.of(a));assertThrows(IllegalArgumentException.class,()->service.overrideAnswerGrade(admin(),4,request()));verify(answers,never()).save(any());}
    @Test void attemptOverrideRequiresJustificationAndRelationships(){GradeOverrideRequest r=new GradeOverrideRequest();assertThrows(IllegalArgumentException.class,()->service.overrideAttemptGrade(admin(),4,r));when(attempts.findById(4)).thenReturn(Optional.of(new QuizAttempt()));assertThrows(IllegalStateException.class,()->service.overrideAttemptGrade(admin(),4,request()));verify(attempts,never()).save(any());}
    @Test void attemptOverrideRejectsNullNegativeAndExcessMarks(){when(attempts.findById(4)).thenReturn(Optional.of(linked()));GradeOverrideRequest r=request();assertThrows(IllegalArgumentException.class,()->service.overrideAttemptGrade(admin(),4,r));r.setUpdatedMarks(BigDecimal.valueOf(-1));assertThrows(IllegalArgumentException.class,()->service.overrideAttemptGrade(admin(),4,r));r.setUpdatedMarks(BigDecimal.valueOf(11));assertThrows(IllegalArgumentException.class,()->service.overrideAttemptGrade(admin(),4,r));verify(attempts,never()).save(any());}
    @Test void historyRequiresAnswerIdAndResolvesIdentity(){assertThrows(IllegalArgumentException.class,()->service.getAnswerVersionHistory(admin(),null));Authentication a=mock(Authentication.class);User u=admin();when(a.getPrincipal()).thenReturn(u);assertSame(u,service.resolveUser(a));}

}
