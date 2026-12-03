package com.olp.service;
import com.olp.dto.QuizRequest;
import com.olp.entity.*;
import com.olp.repository.*;
import com.olp.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class QuizServiceBatch70Test {
    private final CourseRepository courses=mock(CourseRepository.class);
    private final QuizRepository quizzes=mock(QuizRepository.class);
    private final CourseModuleRepository modules=mock(CourseModuleRepository.class);
    private final LessonRepository lessons=mock(LessonRepository.class);
    private final QuizService service=new QuizService(quizzes,null,null,courses,modules,lessons,null,null);
    private final User owner=new User("Teacher","t@example.test","hash","instructor");
    private QuizRequest request(){owner.setId(7);Course c=new Course(owner,"Java","Description",CourseStatus.DRAFT);c.setId(9);when(courses.findById(9)).thenReturn(Optional.of(c));QuizRequest r=new QuizRequest();r.setCourseId(9);r.setTitle("Quiz");return r;}
    @Test void invalidTitleLengthRejected() {QuizRequest r=request();r.setTitle("x".repeat(201));assertThrows(IllegalArgumentException.class,()->service.createQuiz(owner,r));}
    @Test void negativeMarksRejected() {QuizRequest r=request();r.setTotalMarks(BigDecimal.valueOf(-1));assertThrows(IllegalArgumentException.class,()->service.createQuiz(owner,r));}
    @Test void invalidQuestionCountRejected() {QuizRequest r=request();r.setNumberOfQuestions(0);assertThrows(IllegalArgumentException.class,()->service.createQuiz(owner,r));}
    @Test void invalidAttemptCountRejected() {QuizRequest r=request();r.setMaxAttempts(0);assertThrows(IllegalArgumentException.class,()->service.createQuiz(owner,r));}
    @Test void missingHierarchyEntitiesRejected() {owner.setId(7);QuizRequest r=new QuizRequest();r.setModuleId(5);assertThrows(ResourceNotFoundException.class,()->service.createQuiz(owner,r));r.setModuleId(null);r.setLessonId(6);assertThrows(ResourceNotFoundException.class,()->service.createQuiz(owner,r));}
    @Test void validatesAnswerReleaseTiming() {assertEquals("IMMEDIATELY",ReflectionTestUtils.invokeMethod(service,"validateAnswerReleaseTiming"," "));assertEquals("NEVER",ReflectionTestUtils.invokeMethod(service,"validateAnswerReleaseTiming"," never "));assertThrows(IllegalArgumentException.class,()->ReflectionTestUtils.invokeMethod(service,"validateAnswerReleaseTiming","other"));}
    @Test void validatesDuplicateAndNullQuestionIds(){assertThrows(IllegalArgumentException.class,()->ReflectionTestUtils.invokeMethod(service,"validateNoDuplicates",Arrays.asList(1,null)));assertThrows(IllegalArgumentException.class,()->ReflectionTestUtils.invokeMethod(service,"validateNoDuplicates",List.of(1,1)));assertDoesNotThrow(()->{ReflectionTestUtils.invokeMethod(service,"validateNoDuplicates",List.of(1,2));});}
    @Test void availabilityAllowsMissingBoundsButNotReversedDates(){LocalDateTime t=LocalDateTime.of(2026,1,1,0,0);assertDoesNotThrow(()->service.validateAvailabilityWindowBounds(t,null));assertDoesNotThrow(()->service.validateAvailabilityWindowBounds(null,t));assertThrows(IllegalArgumentException.class,()->service.validateAvailabilityWindowBounds(t,t));}
}
