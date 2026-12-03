package com.olp.service;

import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.exception.*;
import com.olp.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StudentQuestionReportingServiceBatch61To62Test {
    private final ReportedQuestionAlertService alerts=mock(ReportedQuestionAlertService.class);
    private final StudentQuestionReportStudentRepository reports=mock(StudentQuestionReportStudentRepository.class);
    private final ExamAttemptRepository exams=mock(ExamAttemptRepository.class);
    private final QuizAttemptRepository quizzes=mock(QuizAttemptRepository.class);
    private final ExamQuestionRepository eqs=mock(ExamQuestionRepository.class);
    private final QuizQuestionRepository qqs=mock(QuizQuestionRepository.class);
    private final StudentQuestionReportingService service=new StudentQuestionReportingService(alerts,reports,exams,quizzes,eqs,qqs);
    private User student() { User u=new User(); u.setId(1); u.setRole("student"); return u; }
    private void status(int expected,org.junit.jupiter.api.function.Executable action) {
        assertEquals(expected,assertThrows(ResponseStatusException.class,action).getStatusCode().value());
    }
    @Test void currentStudentRejectsMissingIdAndWrongRole() {
        Authentication auth=mock(Authentication.class); User u=student();
        when(alerts.resolveUser(auth)).thenReturn(null,u);
        status(403,()->service.currentStudent(auth));
        u.setId(null); status(403,()->service.currentStudent(auth));
        u.setId(1); u.setRole("instructor"); status(403,()->service.currentStudent(auth));
    }
    @Test void missingAndNonPositiveIdentifiersRejected() {
        User u=student(); status(400,()->service.submit(u,null));
        for (StudentQuestionReportCreateRequest r: List.of(
            new StudentQuestionReportCreateRequest(null,2,3,"OTHER","Text",4),
            new StudentQuestionReportCreateRequest(AssessmentType.EXAM,null,3,"OTHER","Text",4),
            new StudentQuestionReportCreateRequest(AssessmentType.EXAM,2,null,"OTHER","Text",4),
            new StudentQuestionReportCreateRequest(AssessmentType.EXAM,2,3,"OTHER","Text",null),
            new StudentQuestionReportCreateRequest(AssessmentType.EXAM,0,3,"OTHER","Text",4),
            new StudentQuestionReportCreateRequest(AssessmentType.EXAM,2,0,"OTHER","Text",4),
            new StudentQuestionReportCreateRequest(AssessmentType.EXAM,2,3,"OTHER","Text",0))) status(400,()->service.submit(u,r));
        verifyNoInteractions(alerts,exams,quizzes,eqs,qqs);
    }
    @Test void explanationAndReasonValidation() {
        User u=student();
        status(400,()->service.submit(u,new StudentQuestionReportCreateRequest(AssessmentType.EXAM,2,3,null,"Text",4)));
        for(String explanation: Arrays.asList(null," ","a".repeat(4001))) status(400,()->service.submit(u,new StudentQuestionReportCreateRequest(AssessmentType.EXAM,2,3,"OTHER",explanation,4)));
    }
    @Test void assignmentCannotBeReported() {
        status(400,()->service.submit(student(),new StudentQuestionReportCreateRequest(AssessmentType.ASSIGNMENT,2,3,"OTHER","Text",4)));
        verifyNoInteractions(alerts);
    }
    @Test void quizAttemptWithoutStudentOrQuizRejected() {
        when(qqs.existsByQuizIdAndQuestionId(2,3)).thenReturn(true);
        QuizAttempt attempt=mock(QuizAttempt.class); when(quizzes.findById(4)).thenReturn(Optional.of(attempt));
        User u=student(); var input=new StudentQuestionReportCreateRequest(AssessmentType.QUIZ,2,3,"OTHER","Text",4);
        status(403,()->service.submit(u,input));
        when(attempt.getStudent()).thenReturn(u); status(403,()->service.submit(u,input));
        verifyNoInteractions(alerts);
    }
    @Test void unknownReportAndInvalidStudent() {
        when(reports.findMineById(1,10)).thenReturn(Optional.empty());
        status(404,()->service.status(student(),10));
        status(403,()->service.history(null));
    }
}
