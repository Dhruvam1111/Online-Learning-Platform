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
class ReportedQuestionAlertServiceBatch202Test {

    @Test void missingCourseAssociationPreventsReportPersistence(){var reported=mock(ReportedQuestionRepository.class);var questions=mock(QuestionRepository.class);var exams=mock(ExamRepository.class);var quizzes=mock(QuizRepository.class);var s=new ReportedQuestionAlertService(reported,mock(StudentQuestionReportRepository.class),questions,exams,quizzes,mock(CourseRepository.class),mock(CourseInstructorRepository.class),mock(UserRepository.class),mock(ApplicationEventPublisher.class));when(questions.findById(202)).thenReturn(Optional.of(new Question()));when(exams.findById(203)).thenReturn(Optional.of(new Exam()));when(quizzes.findById(203)).thenReturn(Optional.of(new Quiz()));var req=new QuestionReportRequest("AMBIGUOUS","Unclear wording",204);for(AssessmentType type:List.of(AssessmentType.EXAM,AssessmentType.QUIZ)){assertEquals("Course association missing for "+type+" id: 203",assertThrows(ResourceNotFoundException.class,()->s.reportQuestion(new User(),type,203,202,req)).getMessage());}verifyNoInteractions(reported);}

}
