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
class QuestionServiceBatch163Test {

    final QuestionRepository questions=mock(QuestionRepository.class); final CourseRepository courses=mock(CourseRepository.class);final QuizQuestionRepository links=mock(QuizQuestionRepository.class);final QuestionService service=new QuestionService(questions,courses,mock(CourseInstructorRepository.class),mock(UserRepository.class),new AutoGradingService(),links);
    final User admin=new User();final Course course=new Course();final Question question=new Question();
    void setup(){admin.setId(1);admin.setRole("admin");admin.setAccountStatus("active");course.setId(2);question.setId(3);question.setCreatedBy(admin);question.setQuestionText("Old");question.setQuestionType(QuestionType.TRUE_FALSE);question.setVersion(1);question.setIsLatest(true);when(courses.findById(2)).thenReturn(Optional.of(course));when(questions.findByIdWithDetails(3)).thenReturn(Optional.of(question));when(questions.save(any(Question.class))).thenAnswer(i->i.getArgument(0));}
    QuestionRequest request(){QuestionRequest r=new QuestionRequest();r.setCourseId(2);r.setQuestionText("New question");r.setQuestionType("SHORT_ANSWER");r.setCorrectAnswer(" Answer ");r.setDifficulty(" Easy ");r.setExplanation(" Explanation ");r.setIsBankQuestion(false);r.setOrigin("MANUAL");return r;}
    @Test void unpublishedQuestionUpdatesMetadataInPlace(){setup();var result=service.updateQuestion(admin,3,request());assertEquals("SHORT_ANSWER",result.getQuestionType());assertEquals("Answer",result.getCorrectAnswer());assertEquals("Easy",question.getDifficulty());assertEquals("Explanation",question.getExplanation());assertFalse(question.getIsBankQuestion());assertEquals("MANUAL",question.getOrigin());assertSame(course,question.getCourse());verify(questions).save(question);}
    @Test void publishedQuestionCreatesVersionAndKeepsOriginalText(){setup();when(links.isQuestionUsedInPublishedQuiz(3)).thenReturn(true);var result=service.updateQuestion(admin,3,request());assertEquals(2,result.getVersion());assertEquals(3,result.getParentQuestionId());assertEquals("Easy",result.getDifficulty());assertEquals("Explanation",result.getExplanation());assertFalse(result.getIsBankQuestion());assertEquals("MANUAL",result.getOrigin());assertFalse(question.getIsLatest());assertEquals("Old",question.getQuestionText());verify(questions,times(2)).save(any(Question.class));}

}
