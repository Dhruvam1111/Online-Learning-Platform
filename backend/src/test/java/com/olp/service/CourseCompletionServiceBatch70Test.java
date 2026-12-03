package com.olp.service;
import com.olp.dto.CourseCompletionCriteriaRequest;
import com.olp.entity.*;
import com.olp.repository.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CourseCompletionServiceBatch70Test {
    private final CourseRepository courses=mock(CourseRepository.class);
    private final CourseCompletionCriteriaRepository criteria=mock(CourseCompletionCriteriaRepository.class);
    private final QuizRepository quizzes=mock(QuizRepository.class);
    private final CourseCompletionService service=new CourseCompletionService(courses,null,criteria,null,null,null,null,null,null,quizzes,null,null,null);
    private final User owner=new User("Teacher","t@example.test","hash","instructor");
    private Course owned(){owner.setId(7);Course c=new Course(owner,"Java","Description",CourseStatus.DRAFT);c.setId(9);when(courses.findById(9)).thenReturn(Optional.of(c));return c;}
    @Test void rejectsOutOfRangeLessonPercentage(){owned();CourseCompletionCriteriaRequest r=new CourseCompletionCriteriaRequest();for(int n:new int[]{-1,101}){r.setMinLessonCompletionPercentage(BigDecimal.valueOf(n));assertThrows(IllegalArgumentException.class,()->service.configureCompletionCriteria(owner,9,r));}}
    @Test void rejectsNegativeQuizMarks(){owned();CourseCompletionCriteriaRequest r=new CourseCompletionCriteriaRequest();r.setMinQuizPassingMarks(BigDecimal.valueOf(-1));assertThrows(IllegalArgumentException.class,()->service.configureCompletionCriteria(owner,9,r));}
    @Test void rejectsOutOfRangeQuizPercentage(){owned();CourseCompletionCriteriaRequest r=new CourseCompletionCriteriaRequest();for(int n:new int[]{-1,101}){r.setMinQuizPassingPercentage(BigDecimal.valueOf(n));assertThrows(IllegalArgumentException.class,()->service.configureCompletionCriteria(owner,9,r));}}
    @Test void mandatoryQuizMustBelongToCourse(){owned();CourseCompletionCriteriaRequest r=new CourseCompletionCriteriaRequest();r.setMandatoryQuizIds(List.of(42));when(quizzes.findByCourseIdOrderByCreatedAtDesc(9)).thenReturn(List.of());assertThrows(IllegalArgumentException.class,()->service.configureCompletionCriteria(owner,9,r));}
    @Test void defaultCriteriaCanBeReadWithoutCertificateRepository(){owned();assertEquals(9,service.getCompletionCriteria(9,owner).getCourseId());assertFalse(service.isCriteriaLocked(9));assertFalse(service.isCriteriaLocked(null));}
}
