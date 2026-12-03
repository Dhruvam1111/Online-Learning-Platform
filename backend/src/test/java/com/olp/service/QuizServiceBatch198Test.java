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
class QuizServiceBatch198Test {

    final QuizRepository quizzes=mock(QuizRepository.class);final LessonRepository lessons=mock(LessonRepository.class);final CourseRepository courses=mock(CourseRepository.class);final QuizService s=new QuizService(quizzes,mock(QuestionRepository.class),mock(QuizQuestionRepository.class),courses,mock(CourseModuleRepository.class),lessons,mock(CourseInstructorRepository.class),mock(UserRepository.class));
    Lesson lesson(Course c){CourseModule m=new CourseModule();m.setId(197);m.setCourse(c);CourseSection sec=new CourseSection();sec.setModule(m);Lesson l=new Lesson();l.setId(198);l.setSection(sec);l.setLessonType(LessonType.QUIZ);return l;}
    @Test void hierarchyCanBeResolvedFromLessonWithoutCourseId(){Course c=new Course();c.setId(196);Lesson l=lesson(c);when(lessons.findById(198)).thenReturn(Optional.of(l));Object result=org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"resolveHierarchyTarget",null,null,198);assertNotNull(result);}
    @Test void lessonInAnotherCourseCannotBeLinked(){Course a=new Course();a.setId(196);Course b=new Course();b.setId(197);assertEquals("Lesson does not belong to the specified course",assertThrows(IllegalArgumentException.class,()->org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"validateHierarchyConsistency",a,null,lesson(b))).getMessage());}
    @Test void blankTitlesAreRejected(){for(String title:Arrays.asList(null,"","  "))assertEquals("Quiz title is required",assertThrows(IllegalArgumentException.class,()->org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"validateQuizTitle",(Object)title)).getMessage());}

}
