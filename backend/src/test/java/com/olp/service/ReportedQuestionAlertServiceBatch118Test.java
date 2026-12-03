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
class ReportedQuestionAlertServiceBatch118Test {

    final ReportedQuestionRepository reports=mock(ReportedQuestionRepository.class);
    final QuestionRepository questions=mock(QuestionRepository.class);
    final QuizRepository quizzes=mock(QuizRepository.class);
    final CourseRepository courses=mock(CourseRepository.class);
    final ApplicationEventPublisher events=mock(ApplicationEventPublisher.class);
    final ReportedQuestionAlertService service=new ReportedQuestionAlertService(reports,mock(StudentQuestionReportRepository.class),questions,mock(ExamRepository.class),quizzes,courses,mock(CourseInstructorRepository.class),mock(UserRepository.class),events);
    @Test void missingQuizCannotBeReported(){Question question=new Question();question.setId(4);when(questions.findById(4)).thenReturn(Optional.of(question));when(quizzes.findById(3)).thenReturn(Optional.empty());QuestionReportRequest request=new QuestionReportRequest("Incorrect answer",null,null);assertEquals("Quiz not found with id: 3",assertThrows(ResourceNotFoundException.class,()->service.reportQuestion(new User(),AssessmentType.QUIZ,3,4,request)).getMessage());verifyNoInteractions(reports,events);}
    @Test void missingCourseCannotExposeInbox(){User admin=new User();admin.setRole("admin");when(courses.findById(2)).thenReturn(Optional.empty());assertEquals("Course not found with id: 2",assertThrows(ResourceNotFoundException.class,()->service.getInstructorInbox(admin,2,null)).getMessage());verifyNoInteractions(reports);}

}
