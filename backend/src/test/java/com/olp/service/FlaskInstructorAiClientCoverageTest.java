package com.olp.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.olp.service.InstructorAiProvider.*;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class FlaskInstructorAiClientCoverageTest {

    @Test
    void constructorsTimeoutsAndBaseUrlNormalization() {
        FlaskInstructorAiClient clamped = new FlaskInstructorAiClient(new ObjectMapper(), "https://ai.example.com/", 9000, 0);
        assertEquals(FlaskInstructorAiClient.MAX_TIMEOUT_MS, clamped.getConnectTimeoutMs());
        assertEquals(FlaskInstructorAiClient.DEFAULT_READ_TIMEOUT_MS, clamped.getReadTimeoutMs());

        FlaskInstructorAiClient blankUrl = new FlaskInstructorAiClient(new ObjectMapper(), "  ", -1, 1500);
        assertEquals(FlaskInstructorAiClient.DEFAULT_CONNECT_TIMEOUT_MS, blankUrl.getConnectTimeoutMs());
        assertEquals(1500, blankUrl.getReadTimeoutMs());

        FlaskInstructorAiClient nullUrl = new FlaskInstructorAiClient(mock(RestTemplate.class), new ObjectMapper(), null);
        assertNotNull(nullUrl);
    }

    @Test
    void suggestQuizQuestionsCoversSuccessParseAndAllFallbacks() {
        RestTemplate rt = mock(RestTemplate.class);
        FlaskInstructorAiClient client = new FlaskInstructorAiClient(rt, new ObjectMapper(), "http://localhost:8000");

        QuestionSuggestionCommand cmd = new QuestionSuggestionCommand(
                "transcript", "vid-1", "Java Streams", 5,
                List.of("MULTIPLE_SELECT", "TRUE_FALSE", "NUMERICAL", "DESCRIPTIVE", "MULTIPLE_CHOICE"), "hard");

        // 1) Non-2xx / null body -> fallback covering all 5 question types
        when(rt.postForEntity(anyString(), any(), eq(String.class)))
                .thenReturn(ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("err"));
        QuestionSuggestionResult r1 = client.suggestQuizQuestions(cmd);
        assertTrue(r1.degraded());
        assertEquals(5, r1.drafts().size());

        when(rt.postForEntity(anyString(), any(), eq(String.class)))
                .thenReturn(ResponseEntity.ok(null));
        assertTrue(client.suggestQuizQuestions(cmd).degraded());

        // 2) Valid JSON but no parseable drafts (non-list, non-map, blank questionText)
        when(rt.postForEntity(anyString(), any(), eq(String.class)))
                .thenReturn(ResponseEntity.ok("{\"questions\":\"bad\"}"));
        QuestionSuggestionCommand blankCmd = new QuestionSuggestionCommand("t", "v", "  ", 0, null, null);
        QuestionSuggestionResult rEmpty = client.suggestQuizQuestions(blankCmd);
        assertTrue(rEmpty.degraded());
        assertEquals(1, rEmpty.drafts().size());

        when(rt.postForEntity(anyString(), any(), eq(String.class)))
                .thenReturn(ResponseEntity.ok("{\"questions\":[\"str\",{\"questionText\":\"  \"}]}"));
        assertTrue(client.suggestQuizQuestions(cmd).degraded());

        // 3) Valid JSON with parsed drafts (null optional fields + valid fields)
        String okJson = "{\"mode\":\"CUSTOM_AI\",\"questions\":[{\"questionText\":\"Q1\",\"questionType\":\"TRUE_FALSE\",\"options\":[\"True\",\" \",null,\"False\"],\"correctAnswer\":\"True\",\"numericalTolerance\":\"0.1\",\"gradingRubric\":\"rubric\",\"explanation\":\"exp\",\"difficulty\":\"EASY\"},{\"questionText\":\"Q2\",\"numericalTolerance\":\"bad\"}]}";
        when(rt.postForEntity(anyString(), any(), eq(String.class)))
                .thenReturn(ResponseEntity.ok(okJson));
        QuestionSuggestionResult rOk = client.suggestQuizQuestions(cmd);
        assertFalse(rOk.degraded());
        assertEquals("CUSTOM_AI", rOk.mode());
        assertEquals(2, rOk.drafts().size());

        // 4) RestClientException & JSON parse Exception
        when(rt.postForEntity(anyString(), any(), eq(String.class))).thenThrow(new RestClientException("timeout"));
        assertTrue(client.suggestQuizQuestions(cmd).degraded());

        when(rt.postForEntity(anyString(), any(), eq(String.class))).thenReturn(ResponseEntity.ok("{invalid-json"));
        assertTrue(client.suggestQuizQuestions(cmd).degraded());
    }

    @Test
    void summarizePerformanceTrendsCoversSuccessAndAllFallbacks() {
        RestTemplate rt = mock(RestTemplate.class);
        FlaskInstructorAiClient client = new FlaskInstructorAiClient(rt, new ObjectMapper(), "http://localhost:8000");

        PerformanceSummaryCommand cmd = new PerformanceSummaryCommand("Algorithms", Map.of(
                "overallCohortAccuracyPercentage", 80,
                "cohortPassRatePercentage", "85.5",
                "averageCourseCompletionPercentage", 70.0,
                "totalEnrolledStudents", 50,
                "atRiskStudentCount", "3",
                "priorityReviewTopics", List.of("Trees", "Graphs", "DP", "Hashing")
        ));

        // 1) Non-2xx & null body
        when(rt.postForEntity(anyString(), any(), eq(String.class)))
                .thenReturn(ResponseEntity.badRequest().body("bad"));
        PerformanceSummaryResult f1 = client.summarizePerformanceTrends(cmd);
        assertTrue(f1.degraded());
        assertEquals(2, f1.strengths().size());
        assertEquals(2, f1.recommendedActions().size());

        when(rt.postForEntity(anyString(), any(), eq(String.class)))
                .thenReturn(ResponseEntity.ok(null));
        assertTrue(client.summarizePerformanceTrends(cmd).degraded());

        // 2) Incomplete summary (all empty/blank)
        when(rt.postForEntity(anyString(), any(), eq(String.class)))
                .thenReturn(ResponseEntity.ok("{\"strengths\":[],\"weakTopics\":[],\"atRiskSummary\":\"  \"}"));
        PerformanceSummaryCommand emptyMetrics = new PerformanceSummaryCommand("Algo", null);
        PerformanceSummaryResult fEmpty = client.summarizePerformanceTrends(emptyMetrics);
        assertTrue(fEmpty.degraded());
        assertEquals(1, fEmpty.recommendedActions().size());

        // 3) Bad number strings in metrics
        PerformanceSummaryCommand badNums = new PerformanceSummaryCommand("Algo", Map.of(
                "overallCohortAccuracyPercentage", "bad",
                "totalEnrolledStudents", "bad"
        ));
        assertTrue(client.summarizePerformanceTrends(badNums).degraded());

        // 4) Success
        String okSummary = "{\"strengths\":[\"Good\"],\"weakTopics\":[\"Loops\"],\"atRiskSummary\":\"2 at risk\",\"recommendedActions\":[\"Practice\"],\"label\":\"L\",\"mode\":\"M\"}";
        when(rt.postForEntity(anyString(), any(), eq(String.class)))
                .thenReturn(ResponseEntity.ok(okSummary));
        PerformanceSummaryResult ok = client.summarizePerformanceTrends(cmd);
        assertFalse(ok.degraded());
        assertEquals("M", ok.mode());

        // 5) RestClientException & parse Exception
        when(rt.postForEntity(anyString(), any(), eq(String.class))).thenThrow(new RestClientException("down"));
        assertTrue(client.summarizePerformanceTrends(cmd).degraded());

        when(rt.postForEntity(anyString(), any(), eq(String.class))).thenReturn(ResponseEntity.ok("{bad"));
        assertTrue(client.summarizePerformanceTrends(cmd).degraded());
    }
}
