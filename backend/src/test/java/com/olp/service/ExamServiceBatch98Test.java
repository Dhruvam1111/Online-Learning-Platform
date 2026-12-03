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
class ExamServiceBatch98Test {

    final CourseRepository courses=mock(CourseRepository.class);
    final ExamRepository exams=mock(ExamRepository.class);
    final ExamService service=new ExamService(exams,mock(ExamQuestionRepository.class),mock(ExamAttemptRepository.class),courses,mock(CourseInstructorRepository.class),mock(EnrollmentRepository.class),mock(CoursePrerequisiteRepository.class),mock(CourseProgressService.class),mock(QuestionRepository.class),mock(UserRepository.class),mock(ApplicationEventPublisher.class));
    User admin(){User u=new User();u.setId(1);u.setRole("admin");return u;}
    ExamCreateRequest request(){ExamCreateRequest r=new ExamCreateRequest();r.setCourseId(2);r.setTitle("Exam");r.setStartWindow(LocalDateTime.of(2030,1,1,10,0));r.setEndWindow(r.getStartWindow().plusHours(2));return r;}
    @Test void creationRequiresCourseTitleAndBothWindows(){
        User a=admin(); assertThrows(IllegalArgumentException.class,()->service.createExam(a,null));
        ExamCreateRequest r=request(); r.setCourseId(null);assertThrows(IllegalArgumentException.class,()->service.createExam(a,r));
        r.setCourseId(2);r.setTitle("  ");assertThrows(IllegalArgumentException.class,()->service.createExam(a,r));
        r.setTitle("Exam");r.setStartWindow(null);assertThrows(IllegalArgumentException.class,()->service.createExam(a,r));
        r.setStartWindow(LocalDateTime.of(2030,1,1,10,0));r.setEndWindow(null);assertThrows(IllegalArgumentException.class,()->service.createExam(a,r));
        verifyNoInteractions(courses,exams);
    }
    @Test void creationRejectsInvalidDurationMarksAndProgress(){
        Course c=new Course();c.setId(2);when(courses.findById(2)).thenReturn(Optional.of(c));User a=admin();ExamCreateRequest r=request();
        r.setDurationMinutes(0);assertThrows(IllegalArgumentException.class,()->service.createExam(a,r));
        r.setDurationMinutes(30);r.setMaxMarks(BigDecimal.valueOf(-1));assertThrows(IllegalArgumentException.class,()->service.createExam(a,r));
        r.setMaxMarks(BigDecimal.TEN);r.setMinProgressPercentage(BigDecimal.valueOf(101));assertThrows(IllegalArgumentException.class,()->service.createExam(a,r));
        r.setMinProgressPercentage(BigDecimal.valueOf(-1));assertThrows(IllegalArgumentException.class,()->service.createExam(a,r));verifyNoInteractions(exams);
    }
    @Test void missingExamRejectedByReadLinkAndPolicyUpdate(){
        User a=admin();assertThrows(ResourceNotFoundException.class,()->service.getExam(a,9));
        assertThrows(ResourceNotFoundException.class,()->service.linkQuestionsToExam(a,9,List.of()));
        assertThrows(ResourceNotFoundException.class,()->service.updateCorrectionPolicy(a,9,null));
    }
    @Test void rejectsAnonymousExamEligibilityAndStart(){assertThrows(InvalidCredentialsException.class,()->service.checkEligibility(null,9));assertThrows(InvalidCredentialsException.class,()->service.startExam(null,9));verifyNoInteractions(exams);}
    @Test void unsupportedAuthenticationPrincipalRejected(){Authentication a=mock(Authentication.class);when(a.getPrincipal()).thenReturn(42);assertThrows(InvalidCredentialsException.class,()->service.resolveUser(a));}

}
