package com.olp.controller;

import com.olp.dto.*;
import com.olp.dto.StudentExamDtos.*;
import com.olp.dto.PaymentSimulationDtos.*;
import com.olp.entity.User;
import com.olp.entity.Coupon;
import com.olp.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.mock.web.MockMultipartFile;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StudentAiAssistantControllerCoverageBatch31Test {
    private final StudentAiLearningService service = mock(StudentAiLearningService.class);
    private final StudentAiAssistantController controller = new StudentAiAssistantController(service);
    private final User user = mock(User.class);
    private Authentication auth() {
        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(user);
        return auth;
    }
    private Authentication invalidAuth() {
        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn("anonymous");
        return auth;
    }

    @Test void rejectsMissingOrWrongPrincipal() {
        assertEquals(401, assertThrows(ResponseStatusException.class, () -> controller.getWeakTopics(4, null)).getStatusCode().value());
        assertEquals(401, assertThrows(ResponseStatusException.class, () -> controller.getWeakTopics(4, invalidAuth())).getStatusCode().value());
        verifyNoInteractions(service);
    }
    @Test void asksAssistant() {
        var request = new AiAskRequest(4, "What is a graph?", "GENERAL", null);
        var expected = mock(AiAskResponse.class);
        when(service.askAssistant(user, request)).thenReturn(expected);
        assertSame(expected, controller.askAssistant(request, auth()).getBody());
    }
    @Test void asksWithPdf() {
        var file = new MockMultipartFile("file", "notes.pdf", "application/pdf", new byte[]{1,2});
        var expected = mock(RagAskResponse.class);
        when(service.askAssistantWithPdf(user, 4, "Explain", 2, 3, file)).thenReturn(expected);
        assertSame(expected, controller.askAssistantWithPdf(4, "Explain", 2, 3, file, auth()).getBody());
    }
    @Test void generatesSummary() {
        var request = new AiSummaryRequest(4, 2, null);
        var expected = mock(AiSummaryResponse.class);
        when(service.generateSummary(user, request)).thenReturn(expected);
        assertSame(expected, controller.generateSummary(request, auth()).getBody());
    }
    @Test void explainsQuestion() {
        var expected = mock(QuestionExplanationResponse.class);
        when(service.getQuestionExplanation(user, 4, 2)).thenReturn(expected);
        assertSame(expected, controller.getQuestionExplanation(4, 2, auth()).getBody());
    }
    @Test void identifiesWeakTopics() {
        var expected = mock(WeakTopicsResponse.class);
        when(service.identifyWeakTopics(user, 4)).thenReturn(expected);
        assertSame(expected, controller.getWeakTopics(4, auth()).getBody());
    }
    @Test void recommendsResources() {
        var expected = mock(ResourceRecommendationResponse.class);
        when(service.recommendLearningResources(user, 4)).thenReturn(expected);
        assertSame(expected, controller.getRecommendations(4, auth()).getBody());
    }

}
