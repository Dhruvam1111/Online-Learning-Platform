package com.olp.controller;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import com.olp.repository.AiLectureSynthesisRepository;
import com.olp.repository.LessonRepository;
import com.olp.service.LlmOrchestrationService;
import java.util.Optional;
import static org.mockito.Mockito.*;

class StudentStudyGuideControllerBatch68Test {
    @Test
    void nonexistentLessonIsRejectedBeforeSynthesisLookup() {
        var lessons = mock(LessonRepository.class);
        var synthesis = mock(AiLectureSynthesisRepository.class);
        var orchestration = mock(LlmOrchestrationService.class);
        when(lessons.findById(42)).thenReturn(Optional.empty());
        var controller = new StudentStudyGuideController(synthesis, lessons, orchestration);
        var ex = assertThrows(IllegalArgumentException.class, () -> controller.getPublishedStudyGuide(42));
        assertEquals("Lesson not found with id: 42", ex.getMessage());
        verifyNoInteractions(synthesis, orchestration);
    }
}
