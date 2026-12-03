package com.olp.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.repository.*;
import com.olp.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AiLectureSynthesisControllerBatch51Test {
    private final LlmOrchestrationService orchestration = mock(LlmOrchestrationService.class);
    private final LectureNotesDocumentRepository notes = mock(LectureNotesDocumentRepository.class);
    private final AiLectureSynthesisRepository syntheses = mock(AiLectureSynthesisRepository.class);
    private final LessonRepository lessons = mock(LessonRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final QuestionRepository questions = mock(QuestionRepository.class);
    private final Authentication auth = mock(Authentication.class);
    private final AiLectureSynthesisController controller = new AiLectureSynthesisController(orchestration, mock(LectureDocumentTextExtractor.class), notes, syntheses, lessons, users, questions, new ObjectMapper());

    private User principal(int id, String role) {
        User user = new User(); user.setId(id); user.setRole(role);
        when(auth.getPrincipal()).thenReturn(user);
        return user;
    }
    private AiLectureSynthesis draft() {
        AiLectureSynthesis draft = new AiLectureSynthesis();
        draft.setId(30); draft.setLessonId(20); draft.setInstructorId(10);
        when(syntheses.findById(30)).thenReturn(Optional.of(draft));
        return draft;
    }
    @Test void listsNotesDocuments() {
        var expected = List.of(new LectureNotesDocument());
        when(notes.findByLessonIdOrderByCreatedAtDesc(20)).thenReturn(expected);
        assertEquals(expected, controller.getNotesDocuments(20).getBody());
    }
    @Test void latestSynthesisNotFoundWhenListEmpty() {
        Lesson lesson = new Lesson(); lesson.setId(20);
        when(lessons.findById(20)).thenReturn(Optional.of(lesson));
        when(syntheses.findByLessonIdOrderByCreatedAtDesc(20)).thenReturn(List.of());
        assertEquals(HttpStatus.NOT_FOUND, controller.getLatestSynthesis(20, auth).getStatusCode());
    }
    @Test void missingLessonRejected() {
        when(lessons.findById(20)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> controller.getLatestSynthesis(20, auth));
    }
    @Test void nullSynthesisRequestCreatesDefaultRequest() {
        principal(10, "instructor");
        AiSynthesisResponse expected = new AiSynthesisResponse();
        when(orchestration.generateSynthesis(eq(20), eq(10), any(AiSynthesisRequest.class))).thenReturn(expected);
        assertSame(expected, controller.triggerSynthesis(20, null, auth).getBody());
    }
    @Test void draftEditPersistsAllProvidedFieldsAndUsesFallbackTitle() throws Exception {
        principal(10, "instructor");
        var draft = draft();
        when(syntheses.save(draft)).thenReturn(draft);
        when(lessons.findById(20)).thenReturn(Optional.empty());
        AiSynthesisResponse expected = new AiSynthesisResponse();
        when(orchestration.mapToResponse(draft, "Lesson 20")).thenReturn(expected);
        AiSynthesisReviewRequest request = new AiSynthesisReviewRequest();
        request.setExecutiveSummary("Updated summary"); request.setFullStudyGuideMarkdown("Updated guide");
        request.setGlossary(List.of()); request.setSpokenNuances(List.of()); request.setQuizQuestions(List.of()); request.setFlashcards(List.of()); request.setInstructorNotes("Reviewed");
        assertSame(expected, controller.updateSynthesisDraft(30, request, auth).getBody());
        assertEquals("Updated summary", draft.getExecutiveSummary());
        assertEquals("Updated guide", draft.getFullStudyGuideMarkdown());
        assertEquals("[]", draft.getGlossaryJson()); assertEquals("[]", draft.getSpokenNuancesJson());
        assertEquals("[]", draft.getQuizQuestionsJson()); assertEquals("[]", draft.getFlashcardsJson());
        assertEquals("Reviewed", draft.getInstructorNotes()); assertNotNull(draft.getReviewedAt());
        verify(syntheses).save(draft);
    }
    @Test void emptyEditPreservesExistingSummaryAndAdminCanEdit() throws Exception {
        principal(99, "admin"); var draft = draft(); draft.setExecutiveSummary("Keep me");
        Lesson lesson = new Lesson(); lesson.setTitle("Real title");
        when(lessons.findById(20)).thenReturn(Optional.of(lesson));
        when(syntheses.save(draft)).thenReturn(draft);
        var expected = new AiSynthesisResponse();
        when(orchestration.mapToResponse(draft, "Real title")).thenReturn(expected);
        assertSame(expected, controller.updateSynthesisDraft(30, new AiSynthesisReviewRequest(), auth).getBody());
        assertEquals("Keep me", draft.getExecutiveSummary());
    }
    @Test void anotherInstructorCannotEditDraft() {
        principal(11, "instructor"); draft();
        assertThrows(AccessDeniedException.class, () -> controller.updateSynthesisDraft(30, new AiSynthesisReviewRequest(), auth));
        verify(syntheses, never()).save(any());
    }
    @Test void unauthenticatedRequestDenied() {
        assertThrows(AccessDeniedException.class, () -> controller.triggerSynthesis(20, null, null));
        assertThrows(AccessDeniedException.class, () -> controller.triggerSynthesis(20, null, auth));
        verifyNoInteractions(orchestration);
    }
    @Test void emailPrincipalResolvesUser() {
        User user = new User(); user.setId(10);
        when(auth.getPrincipal()).thenReturn("teacher@example.com"); when(auth.getName()).thenReturn("teacher@example.com");
        when(users.findByEmail("teacher@example.com")).thenReturn(Optional.of(user));
        var expected = new AiSynthesisResponse();
        when(orchestration.generateSynthesis(eq(20), eq(10), any(AiSynthesisRequest.class))).thenReturn(expected);
        assertSame(expected, controller.triggerSynthesis(20, null, auth).getBody());
    }
    @Test void missingEmailPrincipalIsDenied() {
        when(auth.getPrincipal()).thenReturn("missing@example.com"); when(auth.getName()).thenReturn("missing@example.com");
        when(users.findByEmail("missing@example.com")).thenReturn(Optional.empty());
        assertThrows(AccessDeniedException.class, () -> controller.triggerSynthesis(20, null, auth));
    }
    @Test void nullPublishRequestDoesNotExportQuestions() throws Exception {
        principal(10, "instructor"); var draft = draft();
        when(syntheses.save(draft)).thenReturn(draft);
        when(lessons.findById(20)).thenReturn(Optional.empty());
        var expected = new AiSynthesisResponse();
        when(orchestration.mapToResponse(draft, "Lesson 20")).thenReturn(expected);
        assertSame(expected, controller.publishSynthesis(30, null, auth).getBody());
        assertEquals("PUBLISHED", draft.getReviewStatus()); assertNotNull(draft.getPublishedAt());
        verifyNoInteractions(questions);
    }
}
