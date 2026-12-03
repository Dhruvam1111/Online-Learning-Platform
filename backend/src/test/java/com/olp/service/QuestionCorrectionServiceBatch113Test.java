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
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class QuestionCorrectionServiceBatch113Test {

    final ReportedQuestionRepository reports=mock(ReportedQuestionRepository.class);
    final QuestionRepository questions=mock(QuestionRepository.class);
    final ExamRepository exams=mock(ExamRepository.class);
    final QuizRepository quizzes=mock(QuizRepository.class);
    final ResultVersionRepository versions=mock(ResultVersionRepository.class);
    final ApplicationEventPublisher events=mock(ApplicationEventPublisher.class);
    final QuestionCorrectionService service=new QuestionCorrectionService(reports,questions,exams,quizzes,mock(ExamQuestionRepository.class),mock(QuizQuestionRepository.class),mock(ExamAttemptRepository.class),mock(QuizAttemptRepository.class),mock(QuizAttemptAnswerRepository.class),mock(CourseRepository.class),mock(CourseInstructorRepository.class),mock(UserRepository.class),versions,null,events);
    final User admin=new User();
    void setup(AssessmentType type){admin.setId(1);admin.setRole("admin");Course course=new Course();course.setId(2);ReportedQuestion report=new ReportedQuestion();report.setCourse(course);report.setAssessmentType(type);report.setAssessmentId(3);report.setQuestionId(4);report.setCorrectionApplied(false);when(reports.findById(5)).thenReturn(Optional.of(report));}
    void questionExists(){Question question=new Question();question.setId(4);when(questions.findById(4)).thenReturn(Optional.of(question));}
    @Test void missingQuestionStopsCorrection(){setup(AssessmentType.EXAM);when(questions.findById(4)).thenReturn(Optional.empty());assertEquals("Question not found with id: 4",assertThrows(ResourceNotFoundException.class,()->service.applyCorrection(admin,5,null)).getMessage());verifyNoInteractions(exams,quizzes,versions,events);}
    @Test void missingExamStopsCorrection(){setup(AssessmentType.EXAM);questionExists();when(exams.findById(3)).thenReturn(Optional.empty());assertEquals("Exam not found with id: 3",assertThrows(ResourceNotFoundException.class,()->service.applyCorrection(admin,5,null)).getMessage());verifyNoInteractions(quizzes,versions,events);}
    @Test void missingQuizStopsCorrection(){setup(AssessmentType.QUIZ);questionExists();when(quizzes.findById(3)).thenReturn(Optional.empty());assertEquals("Quiz not found with id: 3",assertThrows(ResourceNotFoundException.class,()->service.applyCorrection(admin,5,null)).getMessage());verifyNoInteractions(exams,versions,events);}

}
