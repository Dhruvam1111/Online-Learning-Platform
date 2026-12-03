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
class QuizServiceBatch95Test {

    final QuizRepository quizzes=mock(QuizRepository.class);final CourseRepository courses=mock(CourseRepository.class);final QuizQuestionRepository questions=mock(QuizQuestionRepository.class);final CourseModuleRepository modules=mock(CourseModuleRepository.class);final LessonRepository lessons=mock(LessonRepository.class);
    final QuizService service=new QuizService(quizzes,mock(QuestionRepository.class),questions,courses,modules,lessons,mock(CourseInstructorRepository.class),mock(UserRepository.class));
    final User owner=new User(); final Course course=new Course();final Quiz quiz=new Quiz();
    void setup(){owner.setId(1);owner.setRole("instructor");course.setId(2);course.setInstructor(owner);quiz.setId(3);quiz.setCourse(course);quiz.setTitle("Old");quiz.setStatus(QuizStatus.DRAFT);when(quizzes.findByIdWithDetails(3)).thenReturn(Optional.of(quiz));when(courses.findById(2)).thenReturn(Optional.of(course));}
    QuizRequest request(){QuizRequest r=new QuizRequest();r.setTitle("Updated quiz");return r;}
    @Test void updatesOptionalFieldsAndPersists(){setup();QuizRequest r=request();r.setDescription("  New description  ");r.setInstructions("  Read carefully  ");r.setTotalMarks(BigDecimal.TEN);r.setPassingMarks(BigDecimal.ONE);r.setFeedbackReleased(true);r.setTimeLimitMinutes(25);r.setNumberOfQuestions(2);r.setMaxAttempts(3);r.setAvailableFrom(LocalDateTime.of(2026,1,1,0,0));r.setAvailableUntil(LocalDateTime.of(2026,1,2,0,0));r.setNegativeMarking(true);r.setPartialMarking(true);r.setNumericTolerance(new BigDecimal("0.1"));r.setIsExam(false);r.setShowCorrectAnswers(false);r.setShowFeedback(true);r.setAnswerReleaseTiming("IMMEDIATELY");when(quizzes.save(quiz)).thenReturn(quiz);
        QuizResponse response=service.updateQuiz(owner,3,r);assertEquals("Updated quiz",response.getTitle());assertEquals("New description",quiz.getDescription());assertEquals("Read carefully",quiz.getInstructions());assertEquals(3,quiz.getMaxAttempts().intValue());assertEquals(new BigDecimal("0.1"),quiz.getNumericTolerance());verify(quizzes).save(quiz);
    }
    @Test void missingModuleRejectsUpdate(){setup();QuizRequest r=request();r.setModuleId(22);assertThrows(ResourceNotFoundException.class,()->service.updateQuiz(owner,3,r));verify(quizzes,never()).save(any());}
    @Test void missingLessonRejectsUpdate(){setup();QuizRequest r=request();r.setLessonId(22);assertThrows(ResourceNotFoundException.class,()->service.updateQuiz(owner,3,r));verify(quizzes,never()).save(any());}
    @Test void cannotMoveQuizToAnotherCourse(){setup();QuizRequest r=request();r.setCourseId(33);assertThrows(IllegalArgumentException.class,()->service.updateQuiz(owner,3,r));verify(quizzes,never()).save(any());}
    @Test void settingsDefaultAttemptsWhenUnset(){quiz.setCourse(course);quiz.setStatus(null);quiz.setMaxAttempts(null);quiz.setTotalMarks(null);QuizSettingsResponse r=service.buildQuizSettingsResponse(quiz,null,LocalDateTime.of(2026,1,1,0,0),4L);assertEquals("DRAFT",r.getStatus());assertEquals(1,r.getMaxAttempts().intValue());assertFalse(r.isMarksConsistent());assertEquals(0,r.getRemainingAttempts().intValue());}

}
