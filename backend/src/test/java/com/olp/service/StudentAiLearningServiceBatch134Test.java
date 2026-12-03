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
class StudentAiLearningServiceBatch134Test {

    final CourseRepository courses=mock(CourseRepository.class);
    final LectureRepository lectures=mock(LectureRepository.class);
    final LectureMaterialRepository materials=mock(LectureMaterialRepository.class);
    final QuestionRepository questions=mock(QuestionRepository.class);
    final QuizAttemptAnswerRepository answers=mock(QuizAttemptAnswerRepository.class);
    final StudentAiLearningService service=new StudentAiLearningService(courses,mock(EnrollmentRepository.class),lectures,materials,questions,answers,mock(ExamAttemptRepository.class),mock(AiLearningQueryRepository.class));
    Lecture lecture(int id,String title){Lecture l=new Lecture();l.setId(id);l.setTitle(title);return l;}
    LectureMaterial material(int id,String title){LectureMaterial m=new LectureMaterial();m.setId(id);m.setTitle(title);return m;}
    @Test void weakTopicRecommendationsPreferMatchingResourcesAndFillWithOtherMaterials(){User student=new User();student.setId(1);Course c=new Course();c.setId(2);c.setTitle("Networks");Question q=new Question();q.setId(3);q.setTopic("Routing");q.setQuestionText("Explain routing");QuizAttemptAnswer a=new QuizAttemptAnswer();a.setQuestion(q);when(courses.findById(2)).thenReturn(Optional.of(c));when(answers.findStudentAnswersByCourse(1,2)).thenReturn(List.of(a));when(lectures.findByCourseIdOrderByOrderIndexAsc(2)).thenReturn(Arrays.asList(null,lecture(4,null),lecture(5,"IP routing"),lecture(6,"Transport")));when(materials.findActiveMaterialsByCourseId(2)).thenReturn(Arrays.asList(null,material(7,null),material(8,"Routing notes"),material(9,"Other notes")));when(questions.findByCourseIdAndTopicAndDifficulty(2,"Routing",null)).thenReturn(List.of(q));var result=service.recommendLearningResources(student,2);assertEquals(List.of("Routing"),result.getTargetedWeakTopics());assertEquals(List.of(5),result.getRecommendedLectures().stream().map(ResourceRecommendationResponse.RecommendedItemDto::getId).toList());assertEquals(List.of(8,9),result.getRecommendedMaterials().stream().map(ResourceRecommendationResponse.RecommendedItemDto::getId).toList());assertEquals(List.of(3),result.getRecommendedPracticeQuestions().stream().map(ResourceRecommendationResponse.RecommendedItemDto::getId).toList());}

}
