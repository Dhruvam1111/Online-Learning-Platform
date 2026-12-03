package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import com.olp.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.fasterxml.jackson.databind.ObjectMapper;

class LlmOrchestrationServiceBatch87Test {

    private final AiLectureSynthesisRepository repo=mock(AiLectureSynthesisRepository.class);
    private final LlmOrchestrationService service=new LlmOrchestrationService(null,repo,null,new ObjectMapper());
    @Test void malformedSynthesisIsSavedWithFallbackFields() {
        when(repo.save(any(AiLectureSynthesis.class))).thenAnswer(i -> i.getArgument(0));
        AiLectureSynthesis saved=ReflectionTestUtils.invokeMethod(service,"persistSynthesisDraft",1,2,null,"{");
        assertEquals("Synthesis generation completed.",saved.getExecutiveSummary());
        assertEquals("# Study Guide",saved.getFullStudyGuideMarkdown());
        assertEquals("DRAFT",saved.getReviewStatus());
        assertEquals(Boolean.FALSE,saved.getPublishedToStudents());
        verify(repo).save(saved);
    }
    @Test void blankDeliverablesDoNotRequireJsonParsing() {
        AiLectureSynthesis e=new AiLectureSynthesis(); e.setGlossaryJson(" "); e.setSpokenNuancesJson(" "); e.setQuizQuestionsJson(" "); e.setFlashcardsJson(" ");
        assertEquals("Networks",service.mapToResponse(e,"Networks").getLessonTitle());
    }
    @Test void absentContextUsesGenericTopicAndModule() {
        assertTrue(service.generateFollowUps(null," ",null).get(0).contains("this topic"));
        assertEquals("Module",service.generateContextualSummary(1,"MODULE",2," ",null).getSourceTitle());
        assertNull(ReflectionTestUtils.invokeMethod(service,"truncateSnippet",null,10));
        assertEquals("abc",ReflectionTestUtils.<String>invokeMethod(service,"truncateSnippet","abc",10));
    }

}
