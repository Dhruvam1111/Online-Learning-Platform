package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import com.olp.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReportedQuestionAlertServiceBatch88Test {

    private final QuizRepository quizzes=mock(QuizRepository.class);
    private final UserRepository users=mock(UserRepository.class);
    private final ReportedQuestionAlertService service=new ReportedQuestionAlertService(null,null,null,null,quizzes,null,null,users,null);
    @Test void quizTitleAndMissingQuizFallback() {
        Quiz quiz=new Quiz(); quiz.setTitle("Routing quiz");
        when(quizzes.findById(1)).thenReturn(Optional.of(quiz));
        when(quizzes.findById(2)).thenReturn(Optional.empty());
        assertEquals("Routing quiz",ReflectionTestUtils.<String>invokeMethod(service,"getAssessmentTitle",AssessmentType.QUIZ,1));
        assertEquals("Quiz #2",ReflectionTestUtils.<String>invokeMethod(service,"getAssessmentTitle",AssessmentType.QUIZ,2));
        assertEquals("ASSIGNMENT #3",ReflectionTestUtils.<String>invokeMethod(service,"getAssessmentTitle",AssessmentType.ASSIGNMENT,3));
    }
    @Test void nullAssociationsAndAdminAccess() {
        User admin=new User(); admin.setRole("admin");
        assertFalse(service.isInstructorOfCourse(null,new Course()));
        assertFalse(service.isInstructorOfCourse(admin,null));
        assertTrue(service.isInstructorOfCourse(admin,new Course()));
    }
    @Test void absentClockResetsAndUnknownPrincipalIsRejected() {
        service.setClock(null);
        assertNotNull(ReflectionTestUtils.getField(service,"clock"));
        when(users.findByEmail("missing@example.test")).thenReturn(Optional.empty());
        assertThrows(InvalidCredentialsException.class, () -> service.resolveUser(new UsernamePasswordAuthenticationToken("missing@example.test",null)));
    }

}
