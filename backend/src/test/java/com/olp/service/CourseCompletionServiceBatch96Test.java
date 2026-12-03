package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.io.IOException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class CourseCompletionServiceBatch96Test {

    final QuizRepository quizzes=mock(QuizRepository.class);final QuizAttemptRepository attempts=mock(QuizAttemptRepository.class);final CourseRepository courses=mock(CourseRepository.class);
    final CourseCompletionService service=new CourseCompletionService(courses,mock(UserRepository.class),mock(CourseCompletionCriteriaRepository.class),mock(CertificateRepository.class),mock(EnrollmentRepository.class),mock(LessonRepository.class),mock(LessonProgressRepository.class),mock(LectureRepository.class),mock(LectureProgressRepository.class),quizzes,attempts,null,null);
    final User student=new User();final Course course=new Course();final CourseCompletionCriteria criteria=new CourseCompletionCriteria();
    Quiz quiz(){student.setId(1);course.setId(2);Quiz q=new Quiz();q.setId(3);q.setTitle("Quiz");q.setTotalMarks(BigDecimal.TEN);q.setPassingMarks(new BigDecimal("4"));when(quizzes.findByCourseIdAndStatusOrderByCreatedAtDesc(2,QuizStatus.PUBLISHED)).thenReturn(List.of(q));return q;}
    QuizAttempt attempt(String marks){QuizAttempt a=new QuizAttempt();a.setObtainedMarks(marks==null?null:new BigDecimal(marks));return a;}
    CompletionEvaluationResult evaluate(){CompletionEvaluationResult r=new CompletionEvaluationResult();ReflectionTestUtils.invokeMethod(service,"evaluateQuizzes",student,course,criteria,r);return r;}
    @Test void bestAttemptPassesAllThresholds(){quiz();criteria.setRequireAllQuizzesPassed(true);criteria.setMinQuizPassingMarks(new BigDecimal("6"));criteria.setMinQuizPassingPercentage(new BigDecimal("70"));criteria.setMandatoryQuizIdList(List.of(3));when(attempts.findByQuizIdAndStudentIdAndStatusOrderByAttemptNumberDesc(3,1,QuizAttemptStatus.SUBMITTED)).thenReturn(List.of(attempt("2"),attempt(null),attempt("8")));CompletionEvaluationResult r=evaluate();assertEquals(1,r.getPassedQuizzes());assertTrue(r.isQuizCriteriaSatisfied());assertTrue(r.isMandatoryQuizzesSatisfied());}
    @Test void failedThresholdsReportMandatoryQuiz(){quiz();criteria.setRequireAllQuizzesPassed(true);criteria.setMinQuizPassingMarks(new BigDecimal("6"));criteria.setMinQuizPassingPercentage(new BigDecimal("70"));criteria.setMandatoryQuizIdList(List.of(3,99));when(attempts.findByQuizIdAndStudentIdAndStatusOrderByAttemptNumberDesc(3,1,QuizAttemptStatus.SUBMITTED)).thenReturn(List.of(attempt("3")));CompletionEvaluationResult r=evaluate();assertEquals(0,r.getPassedQuizzes());assertFalse(r.isQuizCriteriaSatisfied());assertFalse(r.isMandatoryQuizzesSatisfied());assertEquals(List.of(3,99),r.getMissingMandatoryQuizIds());assertEquals(List.of("Quiz","Quiz #99"),r.getMissingMandatoryQuizTitles());}
    @Test void optionalQuizFailureDoesNotBlockGeneralQuizCriteria(){quiz();criteria.setRequireAllQuizzesPassed(false);CompletionEvaluationResult r=evaluate();assertEquals(0,r.getPassedQuizzes());assertTrue(r.isQuizCriteriaSatisfied());}
    @Test void adminScopeExcludesDeletedCourses(){User admin=new User();admin.setId(1);admin.setRole("admin");Course a=new Course();a.setId(8);Course b=new Course();b.setId(9);b.setDeleted(true);when(courses.findAll()).thenReturn(List.of(a,b));Set<Integer> ids=ReflectionTestUtils.invokeMethod(service,"resolveAndVerifyCourseIds",admin,(Object)null);assertEquals(Set.of(8),ids);}

}
