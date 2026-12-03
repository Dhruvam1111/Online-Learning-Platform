package com.olp.service;

import com.olp.entity.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InstructorMissedTopicsServiceTest {
    private final CourseRepository courses=mock(CourseRepository.class);
    private final CourseInstructorRepository coInstructors=mock(CourseInstructorRepository.class);
    private final QuizAttemptAnswerRepository quizzes=mock(QuizAttemptAnswerRepository.class);
    private final ExamAttemptAnswerRepository exams=mock(ExamAttemptAnswerRepository.class);
    private final ReportedQuestionRepository reports=mock(ReportedQuestionRepository.class);
    private final UserRepository users=mock(UserRepository.class);
    private final InstructorMissedTopicsService service=new InstructorMissedTopicsService(courses,coInstructors,quizzes,exams,reports,users);
    private final User teacher=new User("Teacher","teacher@example.com","hash","instructor","active");
    private final Course course=new Course(teacher,"Networks","Description");
    @BeforeEach void setup(){teacher.setId(7);course.setId(3);when(courses.findById(3)).thenReturn(Optional.of(course));}
    private Question question(int id,String topic,String tags){ Question q=new Question(); q.setId(id);q.setQuestionText("Question "+id);q.setTopic(topic);q.setTags(tags);q.setDefaultMarks(BigDecimal.TEN);return q; }
    private QuizAttemptAnswer quiz(Question q,EvaluationStatus status,String marks,String submitted){
        QuizAttemptAnswer a=new QuizAttemptAnswer();a.setQuestion(q);a.setEvaluationStatus(status);a.setMaxMarks(BigDecimal.TEN);a.setAwardedMarks(marks==null?null:new BigDecimal(marks));a.setSubmittedAnswer(submitted);return a;
    }
    private ExamAttemptAnswer exam(Question q,String marks,String text){
        ExamAttemptAnswer a=new ExamAttemptAnswer(null,q,text,LocalDateTime.of(2026,1,1,12,0));a.setMarksAwarded(marks==null?null:new BigDecimal(marks));return a;
    }
    @Test void resolvesUserAndRejectsMissingUser(){
        Authentication auth=mock(Authentication.class); assertThrows(InvalidCredentialsException.class,()->service.resolveUser(null));
        assertThrows(InvalidCredentialsException.class,()->service.resolveUser(auth));
        when(auth.getPrincipal()).thenReturn(teacher);assertSame(teacher,service.resolveUser(auth));
        when(auth.getPrincipal()).thenReturn("teacher@example.com");when(auth.getName()).thenReturn("teacher@example.com");
        assertThrows(InvalidCredentialsException.class,()->service.resolveUser(auth));
        when(users.findByEmail("teacher@example.com")).thenReturn(Optional.of(teacher));assertSame(teacher,service.resolveUser(auth));
    }
    @Test void emptyCourseAnalyticsUsesDefaults(){
        var r=service.getMissedTopicsAnalytics(teacher,3,null,null,null,null,null,null,null,null);
        assertEquals(0,r.getTotalEvaluatedResponses());assertEquals(0.0,r.getOverallAccuracyPercentage(),0.001);assertTrue(r.getTopMissedQuestions().isEmpty());
        assertNotNull(service.getMissedTopicsAiFeed(teacher,3,null,null,null,null,null,null));
        verify(quizzes, times(2)).findSubmittedAnswersForAnalytics(3,null,false,null,null);
        verify(exams, times(2)).findSubmittedAnswersForAnalytics(3,null,false,null,null);
    }
    @Test void aggregatesQuizExamAndReportsWithPendingGrading(){
        Question q=question(10," Routing ","IP, TCP;IP| "), q2=question(11,null,null);
        when(quizzes.findSubmittedAnswersForAnalytics(3,null,false,null,null)).thenReturn(Arrays.asList(null,new QuizAttemptAnswer(),quiz(q,EvaluationStatus.CORRECT,"10","yes"),quiz(q,EvaluationStatus.INCORRECT,"0","wrong"),quiz(q,EvaluationStatus.PARTIALLY_CORRECT,"5","partial"),quiz(q,EvaluationStatus.UNANSWERED,null,null),quiz(q,EvaluationStatus.MANUAL_GRADING_REQUIRED,null,"pending"),quiz(q2,EvaluationStatus.INVALID_SUBMISSION,"0","wrong")));
        when(exams.findSubmittedAnswersForAnalytics(3,null,false,null,null)).thenReturn(List.of(exam(q,"10","yes"),exam(q,"4","partial"),exam(q,"0","wrong"),exam(q,null," "),exam(q,null,"pending")));
        ReportedQuestion report=new ReportedQuestion();report.setQuestionId(10);report.setReportCount(2);when(reports.findByCourseId(3)).thenReturn(List.of(report));
        var result=service.getMissedTopicsAnalytics(teacher,3,10,"ALL",null,null,null,false,30.0,3);
        assertEquals(9,result.getTotalEvaluatedResponses());assertEquals(22.2,result.getOverallAccuracyPercentage(),0.001);
        assertEquals(2,result.getTopMissedQuestions().size());
        var metric=result.getTopMissedQuestions().stream().filter(x->x.getQuestionId()==10).findFirst().orElseThrow();
        assertEquals("MIXED",metric.getAssessmentScope());assertEquals("Routing",metric.getTopic());assertEquals(List.of("IP","TCP"),metric.getTags());
        assertEquals(8,metric.getTotalAttempts());assertEquals(2,metric.getCorrectCount());assertEquals(2,metric.getPartiallyCorrectCount());assertEquals(2,metric.getIncorrectCount());assertEquals(2,metric.getUnansweredCount());assertEquals(2,metric.getPendingGradingCount());assertEquals(2,metric.getReportedCount());assertTrue(metric.isPossiblyAmbiguous());
        assertEquals(1,service.getMissedQuestions(teacher,3,10,"ALL",null,null,null,false,true,30.0,3).size());
    }
    @Test void quizPublishedMarksDetermineCorrectness(){
        Question q=question(12,"Topic","tag");
        when(quizzes.findSubmittedAnswersForAnalytics(3,5,true,null,null)).thenReturn(List.of(quiz(q,EvaluationStatus.PUBLISHED,"10","yes"),quiz(q,EvaluationStatus.EVALUATED_UNPUBLISHED,"3","partial"),quiz(q,EvaluationStatus.PUBLISHED,"0"," "),quiz(q,EvaluationStatus.PUBLISHED,"0","wrong")));
        var result=service.getMissedTopicsAnalytics(teacher,3,0,"quiz",5,null,null,true,0.0,1);
        var m=result.getTopMissedQuestions().get(0);assertEquals(4,m.getTotalAttempts());assertEquals(1,m.getCorrectCount());assertEquals(1,m.getPartiallyCorrectCount());assertEquals(1,m.getUnansweredCount());assertEquals(1,m.getIncorrectCount());assertEquals("QUIZ",m.getAssessmentScope());
        verifyNoInteractions(exams);
    }
    @Test void examScopeFiltersAndPendingOnlyQuestionIsExcluded(){
        Question pending=question(13,"Pending",null), q=question(14,"Topic",null);
        when(exams.findSubmittedAnswersForAnalytics(eq(3),eq(6),eq(false),any(LocalDateTime.class),any(LocalDateTime.class))).thenReturn(List.of(exam(pending,null,"pending"),exam(q,"10","yes")));
        var result=service.getMissedTopicsAnalytics(teacher,3,500,"EXAM",6,"2026-01-01","2026-01-31",false,100.0,1);
        assertEquals(1,result.getTotalEvaluatedResponses());assertEquals(100.0,result.getOverallAccuracyPercentage(),0.001);assertEquals(1,result.getTopMissedQuestions().size());assertEquals("EXAM",result.getTopMissedQuestions().get(0).getAssessmentScope());
        verifyNoInteractions(quizzes);
    }
    @Test void rejectsInvalidInputAndUnauthorizedAccess(){
        assertThrows(InvalidCredentialsException.class,()->service.getMissedTopicsAnalytics(null,3,null,null,null,null,null,null,null,null));
        assertThrows(IllegalArgumentException.class,()->service.getMissedTopicsAnalytics(teacher,null,null,null,null,null,null,null,null,null));
        assertThrows(ResourceNotFoundException.class,()->service.getMissedTopicsAnalytics(teacher,99,null,null,null,null,null,null,null,null));
        User other=new User("Other","other@example.com","hash","instructor","active");other.setId(8);
        assertThrows(AccessDeniedException.class,()->service.getMissedTopicsAnalytics(other,3,null,null,null,null,null,null,null,null));
        assertThrows(IllegalArgumentException.class,()->service.getMissedTopicsAnalytics(teacher,3,null,"bad",null,null,null,null,null,null));
        assertThrows(IllegalArgumentException.class,()->service.getMissedTopicsAnalytics(teacher,3,null,null,null,null,null,null,101.0,null));
        assertThrows(IllegalArgumentException.class,()->service.getMissedTopicsAnalytics(teacher,3,null,null,null,"bad",null,null,null,null));
        assertThrows(IllegalArgumentException.class,()->service.getMissedTopicsAnalytics(teacher,3,null,null,null,"2026-02-01","2026-01-01",null,null,null));
    }
}
