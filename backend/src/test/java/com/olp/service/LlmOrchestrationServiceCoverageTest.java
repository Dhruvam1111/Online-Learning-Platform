package com.olp.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.olp.entity.AiLectureSynthesis;
import com.olp.entity.Lesson;
import com.olp.dto.AiSynthesisRequest;
import com.olp.repository.AiLectureSynthesisRepository;
import com.olp.repository.LessonRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.*;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.util.MultiValueMap;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LlmOrchestrationServiceCoverageTest {
    private final ObjectMapper mapper = new ObjectMapper();
    private final RestTemplate http = mock(RestTemplate.class);
    private final LectureContextPyramidService pyramid = mock(LectureContextPyramidService.class);
    private final AiLectureSynthesisRepository drafts = mock(AiLectureSynthesisRepository.class);
    private final LessonRepository lessons = mock(LessonRepository.class);
    private final LlmOrchestrationService service = new LlmOrchestrationService(pyramid,drafts,lessons,mapper);
    LlmOrchestrationServiceCoverageTest() {
        ReflectionTestUtils.setField(service,"restTemplate",http);
        ReflectionTestUtils.setField(service,"aiServiceUrl","http://example.invalid/synthesize");
    }
    @Test void synthesisRejectsUnknownLesson() {
        when(lessons.findById(1)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.generateSynthesis(1,2,new AiSynthesisRequest()));
        verifyNoInteractions(http,drafts,pyramid);
    }
    @Test void synthesisPersistsRemoteDraft() {
        Lesson lesson = new Lesson(); lesson.setId(1); lesson.setTitle("Networks");
        when(lessons.findById(1)).thenReturn(Optional.of(lesson));
        when(pyramid.assembleContextPyramid(any(),any(),any(),any(),any(),any())).thenReturn(Map.of());
        when(http.postForEntity(eq("http://example.invalid/synthesize"),any(),eq(String.class)))
            .thenReturn(ResponseEntity.ok("{\"executiveSummary\":\"Remote summary\",\"glossary\":[],\"spokenNuances\":[],\"quizQuestions\":[],\"flashcards\":[]}"));
        when(drafts.save(any(AiLectureSynthesis.class))).thenAnswer(i -> i.getArgument(0));
        var result = service.generateSynthesis(1,2,new AiSynthesisRequest());
        assertEquals("Remote summary",result.getExecutiveSummary());
        assertEquals("DRAFT",result.getReviewStatus());
        assertFalse(result.getPublishedToStudents());
    }
    @Test void assistantUsesRemoteResponseAndFallback() throws Exception {
        String url = "http://example.invalid/assistant";
        when(http.postForEntity(eq(url),any(),eq(JsonNode.class)))
            .thenReturn(ResponseEntity.ok(mapper.readTree("{\"response\":\"Remote answer\"}")))
            .thenReturn(ResponseEntity.ok(mapper.readTree("{\"response\":\"  \"}")))
            .thenReturn(ResponseEntity.ok(mapper.readTree("{}")))
            .thenReturn(ResponseEntity.status(503).build());
        assertEquals("Remote answer", service.generateAssistantResponse("Question","Course","Topic",""));
        assertTrue(service.generateAssistantResponse(null,null,null,null).contains("Course Content"));
        String reply = service.generateAssistantResponse("q","Course","Topic","\nAttached Materials: hidden\nOne\nTwo\nThree\nFour");
        assertTrue(reply.contains("> One")); assertTrue(reply.contains("> Three"));
        assertFalse(reply.contains("> Four")); assertFalse(reply.contains("hidden"));
        assertTrue(service.generateAssistantResponse("q"," "," "," ").contains("core syllabus"));
    }
    @Test void assistantSupportsBaseUrlWithoutSynthesize() throws Exception {
        ReflectionTestUtils.setField(service,"aiServiceUrl","http://example.invalid");
        when(http.postForEntity(eq("http://example.invalid/assistant"),any(),eq(JsonNode.class)))
            .thenReturn(ResponseEntity.ok(mapper.readTree("{\"response\":\"ok\"}")));
        assertEquals("ok",service.generateAssistantResponse("q","c","t","s"));
    }
    @Test void ragMapsCitationsAndSendsPdf() throws Exception {
        when(http.postForEntity(eq("http://example.invalid/assistant/ask-with-pdf"),any(),eq(JsonNode.class)))
            .thenAnswer(i -> {
                HttpEntity<?> entity = i.getArgument(1);
                MultiValueMap<?,?> body = (MultiValueMap<?,?>) entity.getBody();
                assertNotNull(body);
                assertEquals("Q",body.get("question").get(0));
                assertEquals("video",body.get("videoId").get(0));
                assertEquals("transcript",body.get("transcriptText").get(0));
                assertEquals("notes.pdf",((ByteArrayResource)body.get("file").get(0)).getFilename());
                return ResponseEntity.ok(mapper.readTree("{\"answer\":\"Grounded\",\"pdfCharactersExtracted\":22,\"citations\":[{\"lectureTitle\":\"Lecture\",\"timestamp\":\"00:05\",\"startSeconds\":5,\"excerpt\":\"Evidence\"},{}]}"));
            });
        var result = service.askWithPdfRag(" Q ",new byte[]{1},"notes.pdf"," video ","Lecture","Course"," transcript ");
        assertEquals("Grounded",result.getAnswer()); assertEquals("GEMINI_RAG",result.getMode());
        assertEquals(22,result.getPdfCharactersExtracted()); assertEquals(2,result.getCitations().size());
        assertEquals("Evidence",result.getCitations().get(0).getExcerpt());
        assertEquals("Lecture",result.getCitations().get(1).getLectureTitle());
    }
    @Test void ragDefaultsAndFallsBackWithoutPdf() {
        ReflectionTestUtils.setField(service,"aiServiceUrl",null);
        when(http.postForEntity(eq("http://localhost:8000/assistant/ask-with-pdf"),any(),eq(JsonNode.class)))
            .thenThrow(new IllegalStateException("offline"));
        var result = service.askWithPdfRag(null,null,null,null,null,null,null);
        assertEquals("",result.getQuestion()); assertEquals("Course Content",result.getContextTitle());
        assertEquals("DETERMINISTIC_FALLBACK",result.getMode()); assertTrue(result.getAnswer().contains("Course Content"));
    }
    @Test void summariesAndFollowUpsHandleMissingAndLongContent() {
        assertTrue(service.generateFollowUps(null," ",null).get(0).contains("this topic"));
        assertTrue(service.generateContextualSummary(1,"LESSON",2,null,null).getSummary().contains("Module"));
        String snippet = "x".repeat(251);
        String summary = service.generateContextualSummary(1,"LESSON",2,"Topic",snippet).getSummary();
        assertTrue(summary.contains("x".repeat(250)+"...")); assertFalse(summary.contains(snippet));
    }
    @Test void mapsEmptyAndMalformedDeliverableJsonWithoutThrowing() {
        AiLectureSynthesis entity = new AiLectureSynthesis(); entity.setId(3);
        entity.setGlossaryJson(" "); entity.setSpokenNuancesJson(" ");
        entity.setQuizQuestionsJson(" "); entity.setFlashcardsJson(" ");
        assertEquals(3,service.mapToResponse(entity,"Lesson").getId());
        entity.setGlossaryJson("not json");
        assertEquals("Lesson",service.mapToResponse(entity,"Lesson").getLessonTitle());
    }
}
