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
class StudentAiLearningServiceBatch162Test {

    final CourseRepository courses=mock(CourseRepository.class); final EnrollmentRepository enrollment=mock(EnrollmentRepository.class); final LectureRepository lectures=mock(LectureRepository.class); final LectureMaterialRepository materials=mock(LectureMaterialRepository.class); final AiLearningQueryRepository logs=mock(AiLearningQueryRepository.class); final LlmOrchestrationService llm=mock(LlmOrchestrationService.class); final LessonRepository lessons=mock(LessonRepository.class); final AiLectureSynthesisRepository synthesis=mock(AiLectureSynthesisRepository.class);
    final StudentAiLearningService service=new StudentAiLearningService(courses,enrollment,lectures,materials,mock(QuestionRepository.class),mock(QuizAttemptAnswerRepository.class),mock(ExamAttemptRepository.class),logs,llm,lessons,null,synthesis);
    final User student=new User(); final Course course=new Course(); final Lecture lecture=new Lecture(); final LectureMaterial material=new LectureMaterial();
    void setup(){student.setId(1);student.setRole("student");course.setId(2);course.setTitle("Networks");course.setLearningOutcomesList(List.of("Understand routing"));lecture.setId(3);lecture.setTitle("Routing");material.setId(4);material.setTitle("Routing notes");material.setFileType("PDF");when(courses.findById(2)).thenReturn(Optional.of(course));when(enrollment.existsByStudentIdAndCourseId(1,2)).thenReturn(true);when(logs.save(any(AiLearningQuery.class))).thenAnswer(i->i.getArgument(0));when(lectures.findByIdAndCourseId(3,2)).thenReturn(Optional.of(lecture));when(materials.findByLectureIdAndDeletedAtIsNullOrderByOrderIndexAscIdAsc(3)).thenReturn(List.of(material));}
    AiAskRequest ask(String type,int id){AiAskRequest r=new AiAskRequest();r.setCourseId(2);r.setContextType(type);r.setContextId(id);r.setPrompt("Explain routing");return r;}
    @Test void lectureContextIncludesOutcomesAndAttachedNotes(){setup();var result=service.askAssistant(student,ask("LECTURE",3));assertEquals("Routing",result.getContextTitle());verify(llm).generateAssistantResponse(eq("Explain routing"),eq("Networks"),eq("Routing"),argThat(s->s.contains("Understand routing")&&s.contains("Routing notes")));verify(logs).save(any(AiLearningQuery.class));}
    @Test void materialContextIncludesFileType(){setup();when(materials.findByIdAndDeletedAtIsNull(4)).thenReturn(Optional.of(material));when(materials.existsByIdAndCourseId(4,2)).thenReturn(true);assertEquals("Routing notes",service.askAssistant(student,ask("MATERIAL",4)).getContextTitle());verify(llm).generateAssistantResponse(eq("Explain routing"),eq("Networks"),eq("Routing notes"),contains("Type: PDF"));}
    @Test void lectureSummaryUsesLectureSourceAndAttachedMaterial(){setup();AiSummaryRequest req=new AiSummaryRequest();req.setCourseId(2);req.setLectureId(3);var result=service.generateSummary(student,req);assertEquals("LECTURE",result.getSourceType());assertEquals(3,result.getSourceId());assertEquals("Routing",result.getSourceTitle());verify(llm).generateContextualSummary(eq(2),eq("LECTURE"),eq(3),eq("Routing"),contains("Routing notes"));}
    @Test void lessonContextUsesPublishedSynthesis(){setup();Lesson lesson=new Lesson();lesson.setId(5);lesson.setTitle("IP addressing");AiLectureSynthesis s=new AiLectureSynthesis();s.setExecutiveSummary("Subnet masks");when(lessons.findById(5)).thenReturn(Optional.of(lesson));when(synthesis.findPublishedByLessonId(5)).thenReturn(List.of(s));assertEquals("IP addressing",service.askAssistant(student,ask("LESSON",5)).getContextTitle());verify(llm).generateAssistantResponse(eq("Explain routing"),eq("Networks"),eq("IP addressing"),contains("Synthesis Summary: Subnet masks"));}

}
