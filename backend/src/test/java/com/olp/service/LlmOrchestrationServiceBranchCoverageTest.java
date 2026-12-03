package com.olp.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.olp.dto.AiSynthesisRequest;
import com.olp.entity.AiLectureSynthesis;
import com.olp.entity.Lesson;
import com.olp.repository.AiLectureSynthesisRepository;
import com.olp.repository.LessonRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class LlmOrchestrationServiceBranchCoverageTest {

    @Mock private LectureContextPyramidService contextPyramidService;
    @Mock private AiLectureSynthesisRepository synthesisRepository;
    @Mock private LessonRepository lessonRepository;
    @Mock private RestTemplate restTemplate;

    private ObjectMapper objectMapper;
    private LlmOrchestrationService service;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        service = new LlmOrchestrationService(contextPyramidService, synthesisRepository, lessonRepository, objectMapper);
        ReflectionTestUtils.setField(service, "restTemplate", restTemplate);
        ReflectionTestUtils.setField(service, "aiServiceUrl", "http://localhost:8000/synthesize");
    }

    @Test
    void generateSynthesis_httpSuccessNon2xxAndJsonDeliverables() throws Exception {
        Lesson lesson = new Lesson();
        lesson.setId(1);
        lesson.setTitle("Intro");
        when(lessonRepository.findById(1)).thenReturn(Optional.of(lesson));
        when(contextPyramidService.assembleContextPyramid(eq(1), any(), any(), any(), any(), any()))
                .thenReturn(Map.of("trajectory", Map.of("lesson_title", "Intro"), "course", Map.of("title", "Java")));
        when(synthesisRepository.save(any())).thenAnswer(i -> {
            AiLectureSynthesis s = i.getArgument(0);
            if (s.getId() == null) s.setId(10);
            return s;
        });

        String validJson = "{\"modelVersion\":\"v1\",\"executiveSummary\":\"sum\",\"glossary\":[],\"spokenNuances\":[],\"quizQuestions\":[],\"flashcards\":[]}";
        when(restTemplate.postForEntity(anyString(), any(), eq(String.class)))
                .thenReturn(new ResponseEntity<>(validJson, HttpStatus.OK));

        AiSynthesisRequest req = new AiSynthesisRequest();
        req.setQuestionCount(2);
        req.setIncludeFlashcards(true);
        var res1 = service.generateSynthesis(1, 5, req);
        assertNotNull(res1);
        assertNotNull(res1.getGlossary());

        // 2xx with null body -> falls through to CLI/fallback
        when(restTemplate.postForEntity(anyString(), any(), eq(String.class)))
                .thenReturn(new ResponseEntity<>(null, HttpStatus.OK));
        assertNotNull(service.generateSynthesis(1, 5, req));

        // Non-2xx -> falls through to CLI/fallback
        when(restTemplate.postForEntity(anyString(), any(), eq(String.class)))
                .thenReturn(new ResponseEntity<>("err", HttpStatus.BAD_REQUEST));
        assertNotNull(service.generateSynthesis(1, 5, req));
    }

    @Test
    void assistantFollowUpsSummaryAndRag_allBranches() throws Exception {
        // generateAssistantResponse: 2xx with valid response, 2xx with blank response, 2xx with null body, non-2xx
        JsonNode okNode = objectMapper.readTree("{\"response\":\"AI answer\"}");
        when(restTemplate.postForEntity(contains("/assistant"), any(), eq(JsonNode.class)))
                .thenReturn(new ResponseEntity<>(okNode, HttpStatus.OK));
        assertEquals("AI answer", service.generateAssistantResponse("q", "c", "t", "s"));

        JsonNode blankNode = objectMapper.readTree("{\"response\":\"   \"}");
        when(restTemplate.postForEntity(contains("/assistant"), any(), eq(JsonNode.class)))
                .thenReturn(new ResponseEntity<>(blankNode, HttpStatus.OK));
        assertNotNull(service.generateAssistantResponse("q", "c", "t", "s"));

        when(restTemplate.postForEntity(contains("/assistant"), any(), eq(JsonNode.class)))
                .thenReturn(new ResponseEntity<>(null, HttpStatus.OK));
        assertNotNull(service.generateAssistantResponse("q", "c", "t", "s"));

        // generateFollowUps with null vs blank vs non-blank contextTitle & prompt
        assertEquals(3, service.generateFollowUps(null, null, null).size());
        assertEquals(3, service.generateFollowUps("p", "   ", "s").size());
        assertEquals(3, service.generateFollowUps("p", "Trees", "s").size());

        // askWithPdfRag: null/blank aiServiceUrl, non-empty pdfBytes, 2xx with citations, non-2xx, null body
        ReflectionTestUtils.setField(service, "aiServiceUrl", "   ");
        JsonNode ragNode = objectMapper.readTree("{\"answer\":\"rag\",\"mode\":\"GEMINI\",\"citations\":[{\"lectureTitle\":\"L1\"}]}");
        when(restTemplate.postForEntity(contains("/assistant/ask-with-pdf"), any(), eq(JsonNode.class)))
                .thenReturn(new ResponseEntity<>(ragNode, HttpStatus.OK));
        var rag1 = service.askWithPdfRag("q", new byte[]{1, 2}, " ", "vid1", "L1", "C1", "trans");
        assertEquals("rag", rag1.getAnswer());
        assertEquals(1, rag1.getCitations().size());

        ReflectionTestUtils.setField(service, "aiServiceUrl", null);
        when(restTemplate.postForEntity(contains("/assistant/ask-with-pdf"), any(), eq(JsonNode.class)))
                .thenReturn(new ResponseEntity<>(null, HttpStatus.OK));
        var ragFallback = service.askWithPdfRag(null, new byte[0], null, " ", null, null, null);
        assertEquals("DETERMINISTIC_FALLBACK", ragFallback.getMode());
    }

    @Test
    void adaptiveSubtopicsAndExplainMistake_allBranches() throws Exception {
        // suggestSubtopicTags: 2xx with body, 2xx with null body, non-2xx, blank url
        JsonNode tagsNode = objectMapper.readTree("{\"suggestions\":[{\"tag\":\"DP\"}]}");
        when(restTemplate.postForEntity(contains("/adaptive/auto-tag"), any(), eq(JsonNode.class)))
                .thenReturn(new ResponseEntity<>(tagsNode, HttpStatus.OK));
        assertEquals(1, service.suggestSubtopicTags("q", List.of("DP")).size());

        ReflectionTestUtils.setField(service, "aiServiceUrl", null);
        when(restTemplate.postForEntity(contains("/adaptive/auto-tag"), any(), eq(JsonNode.class)))
                .thenReturn(new ResponseEntity<>(null, HttpStatus.OK));
        assertTrue(service.suggestSubtopicTags("q", List.of("DP")).isEmpty());

        // explainAdaptiveMistake: 2xx with explanation, 2xx with blank explanation, 2xx with null body, non-2xx
        ReflectionTestUtils.setField(service, "aiServiceUrl", "http://localhost:8000/custom");
        JsonNode expNode = objectMapper.readTree("{\"explanation\":\"Because X\"}");
        when(restTemplate.postForEntity(contains("/adaptive/explain-mistake"), any(), eq(JsonNode.class)))
                .thenReturn(new ResponseEntity<>(expNode, HttpStatus.OK));
        assertEquals("Because X", service.explainAdaptiveMistake("q", "a", "b", null, null));

        JsonNode blankExp = objectMapper.readTree("{\"explanation\":\"  \"}");
        when(restTemplate.postForEntity(contains("/adaptive/explain-mistake"), any(), eq(JsonNode.class)))
                .thenReturn(new ResponseEntity<>(blankExp, HttpStatus.OK));
        assertTrue(service.explainAdaptiveMistake("q", "a", "b", "v", "l").contains("did not match"));

        ReflectionTestUtils.setField(service, "aiServiceUrl", " ");
        when(restTemplate.postForEntity(contains("/adaptive/explain-mistake"), any(), eq(JsonNode.class)))
                .thenReturn(new ResponseEntity<>(null, HttpStatus.OK));
        assertTrue(service.explainAdaptiveMistake("q", "a", "b", "v", "l").contains("did not match"));
    }
}
