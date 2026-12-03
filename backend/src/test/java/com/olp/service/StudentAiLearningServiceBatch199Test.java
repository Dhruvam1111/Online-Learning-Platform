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
class StudentAiLearningServiceBatch199Test {

    final CourseRepository courses=mock(CourseRepository.class);final EnrollmentRepository enroll=mock(EnrollmentRepository.class);final LectureRepository lectures=mock(LectureRepository.class);final AiLearningQueryRepository queries=mock(AiLearningQueryRepository.class);final LlmOrchestrationService llm=mock(LlmOrchestrationService.class);final StudentAiLearningService s=new StudentAiLearningService(courses,enroll,lectures,mock(LectureMaterialRepository.class),mock(QuestionRepository.class),mock(QuizAttemptAnswerRepository.class),mock(ExamAttemptRepository.class),queries,llm,mock(LessonRepository.class),null,mock(AiLectureSynthesisRepository.class));
    @Test void courseRagDefaultsToFirstLectureAndRecordsQuery(){User u=new User();u.setId(196);u.setRole("student");Course c=new Course();c.setId(197);c.setTitle("Networks");Lecture l=new Lecture();l.setId(198);l.setTitle("Routing");l.setVideoId("video123");when(courses.findById(197)).thenReturn(Optional.of(c));when(enroll.existsByStudentIdAndCourseId(196,197)).thenReturn(true);when(lectures.findByCourseIdOrderByOrderIndexAsc(197)).thenReturn(List.of(l));RagAskResponse response=new RagAskResponse();response.setAnswer("Routing answer");when(llm.askWithPdfRag("Explain routing",null,null,"video123","Routing","Networks",null)).thenReturn(response);when(queries.save(any(AiLearningQuery.class))).thenAnswer(i->i.getArgument(0));assertSame(response,s.askAssistantWithPdf(u,197,"Explain routing",null,null,null));verify(llm).askWithPdfRag("Explain routing",null,null,"video123","Routing","Networks",null);verify(queries).save(any(AiLearningQuery.class));}

}
