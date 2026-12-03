package com.olp.controller;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.repository.*;
import com.olp.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class AiLectureSynthesisControllerBatch215Test {
    final ObjectMapper mapper=new ObjectMapper();final LessonRepository lessons=mock(LessonRepository.class);final AiLectureSynthesisRepository syntheses=mock(AiLectureSynthesisRepository.class);final QuestionRepository questions=mock(QuestionRepository.class);final Authentication auth=mock(Authentication.class);final AiLectureSynthesisController c=new AiLectureSynthesisController(mock(LlmOrchestrationService.class),mock(LectureDocumentTextExtractor.class),mock(LectureNotesDocumentRepository.class),syntheses,lessons,mock(UserRepository.class),questions,mapper);
    AiLectureSynthesis setup(String json){User u=new User();u.setId(214);u.setRole("instructor");when(auth.getPrincipal()).thenReturn(u);AiLectureSynthesis a=new AiLectureSynthesis();a.setId(215);a.setInstructorId(214);a.setLessonId(216);a.setQuizQuestionsJson(json);when(syntheses.findById(215)).thenReturn(Optional.of(a));when(syntheses.save(a)).thenReturn(a);return a;}
    @Test void exportedQuestionUsesCourseAndDefaultsForUnknownType() throws Exception {var q=new AiQuizQuestionDto(1,"Routing?","invalid-type",List.of("A","B"),List.of("A"),"reason",Map.of(),null,null);var a=setup(mapper.writeValueAsString(List.of(q)));Course course=new Course();course.setId(217);CourseModule module=new CourseModule();module.setCourse(course);CourseSection section=new CourseSection();section.setModule(module);Lesson lesson=new Lesson();lesson.setSection(section);lesson.setTitle("Routing");when(lessons.findById(216)).thenReturn(Optional.of(lesson));assertEquals(200,c.publishSynthesis(215,new AiSynthesisPublishRequest(),auth).getStatusCode().value());verify(questions).save(argThat(x->x.getCourse()==course && x.getQuestionType()==QuestionType.MULTIPLE_CHOICE && "Routing".equals(x.getTopic())));assertEquals("PUBLISHED",a.getReviewStatus());}
    @Test void invalidJsonDoesNotUndoPublishing() throws Exception {var a=setup("not json");assertEquals(200,c.publishSynthesis(215,new AiSynthesisPublishRequest(),auth).getStatusCode().value());assertEquals("PUBLISHED",a.getReviewStatus());verifyNoInteractions(questions);}
}
