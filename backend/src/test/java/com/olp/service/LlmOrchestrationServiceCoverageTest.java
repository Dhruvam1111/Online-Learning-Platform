package com.olp.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.olp.dto.RagAskResponse;
import com.olp.repository.AiLectureSynthesisRepository;
import com.olp.repository.LessonRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class LlmOrchestrationServiceCoverageTest {

    @Test
    void suggestSubtopicTagsAndExplainAdaptiveMistakeAndAskFallback() {
        RestTemplate rt = mock(RestTemplate.class);
        ObjectMapper mapper = new ObjectMapper();
        LlmOrchestrationService svc = new LlmOrchestrationService(
                mock(LectureContextPyramidService.class),
                mock(AiLectureSynthesisRepository.class),
                mock(LessonRepository.class),
                mapper);
        ReflectionTestUtils.setField(svc, "restTemplate", rt);
        ReflectionTestUtils.setField(svc, "aiServiceUrl", "http://localhost:8000/synthesize");

        // askWithPdfRag fallback when transcriptText is null
        when(rt.postForEntity(anyString(), any(), eq(JsonNode.class)))
                .thenThrow(new RestClientException("down"));
        RagAskResponse askResp = svc.askWithPdfRag("What is Java?", null, null, "vid1", "Java", "Course", null);
        assertEquals("DETERMINISTIC_FALLBACK", askResp.getMode());

        // suggestSubtopicTags: exception -> empty
        assertTrue(svc.suggestSubtopicTags("Q", List.of("T1")).isEmpty());

        // suggestSubtopicTags: non-2xx / null body -> empty
        when(rt.postForEntity(anyString(), any(), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null));
        assertTrue(svc.suggestSubtopicTags(null, null).isEmpty());

        // suggestSubtopicTags: 200 OK with suggestions (and baseUrl without /synthesize)
        ReflectionTestUtils.setField(svc, "aiServiceUrl", "http://localhost:8000");
        JsonNode okTags = mapper.createObjectNode().set("suggestions",
                mapper.valueToTree(List.of(Map.of("name", "T1", "confidence", 0.9))));
        when(rt.postForEntity(eq("http://localhost:8000/adaptive/auto-tag"), any(), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.ok(okTags));
        assertEquals(1, svc.suggestSubtopicTags("Q", List.of("T1")).size());

        // explainAdaptiveMistake: 200 OK with non-blank explanation
        JsonNode okExp = mapper.createObjectNode().put("explanation", "Because of X");
        when(rt.postForEntity(eq("http://localhost:8000/adaptive/explain-mistake"), any(), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.ok(okExp));
        assertEquals("Because of X", svc.explainAdaptiveMistake("Q", "A", "B", "vid1", "Lec 1"));

        // explainAdaptiveMistake: blank explanation -> fallback
        JsonNode blankExp = mapper.createObjectNode().put("explanation", "   ");
        when(rt.postForEntity(anyString(), any(), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.ok(blankExp));
        assertTrue(svc.explainAdaptiveMistake(null, null, null, null, null).contains("did not match"));

        // explainAdaptiveMistake: exception -> fallback
        ReflectionTestUtils.setField(svc, "aiServiceUrl", "  ");
        when(rt.postForEntity(anyString(), any(), eq(JsonNode.class)))
                .thenThrow(new RestClientException("err"));
        assertTrue(svc.explainAdaptiveMistake("Q", "A", "B", "v", "L").contains("did not match"));
    }
}
