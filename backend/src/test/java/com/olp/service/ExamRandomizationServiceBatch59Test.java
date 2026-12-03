package com.olp.service;

import com.olp.entity.*;
import com.olp.repository.*;
import com.olp.dto.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import java.util.*;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ExamRandomizationServiceBatch59Test {
    private final ExamRepository exams = mock(ExamRepository.class);
    private final ExamBlueprintRepository blueprints = mock(ExamBlueprintRepository.class);
    private final ExamRandomizationService service = new ExamRandomizationService(exams, blueprints,
            mock(QuestionRepository.class), mock(CourseRepository.class), null, null);

    private User admin() {
        User user = mock(User.class);
        when(user.getRole()).thenReturn("admin");
        return user;
    }

    private void existingExam() {
        Exam exam = mock(Exam.class);
        Course course = mock(Course.class);
        when(course.getId()).thenReturn(2);
        when(exam.getCourse()).thenReturn(course);
        when(exams.findById(1)).thenReturn(Optional.of(exam));
    }

    @Test void absentOptionsArePreserved() {
        assertNull(service.shuffleOptions(null, 42).getShuffledJson());
        assertTrue(service.shuffleOptions("text", 42).getPermutation().isEmpty());
        assertEquals("text", service.shuffleOptions("text", 42).getShuffledJson());
    }
    @Test void singleOptionIsNotShuffled() {
        String json = "[\"A\"]";
        var result = service.shuffleOptions(json, 42);
        assertEquals(json, result.getShuffledJson());
        assertTrue(result.getPermutation().isEmpty());
    }
    @Test void malformedJsonIsPreserved() {
        var result = service.shuffleOptions("[invalid", 42);
        assertEquals("[invalid", result.getShuffledJson());
        assertTrue(result.getPermutation().isEmpty());
    }
    @Test void missingAuthenticationRejected() {
        assertThrows(InvalidCredentialsException.class, () -> service.configureBlueprint(null, 1, null));
        verifyNoInteractions(exams);
    }
    @Test void studentCannotConfigureBlueprint() {
        User student = mock(User.class);
        when(student.getRole()).thenReturn("student");
        assertThrows(AccessDeniedException.class, () -> service.configureBlueprint(student, 1, null));
        verifyNoInteractions(exams);
    }
    @Test void nullAndEmptyRulesRejected() {
        existingExam();
        User user = admin();
        assertThrows(IllegalArgumentException.class, () -> service.configureBlueprint(user, 1, null));
        ExamBlueprintRequest request = new ExamBlueprintRequest();
        request.setRules(List.of());
        assertThrows(IllegalArgumentException.class, () -> service.configureBlueprint(user, 1, request));
        verifyNoInteractions(blueprints);
    }
    @Test void emptyBlueprintCannotGenerateSets() {
        existingExam();
        when(blueprints.findByExamIdOrderByOrderIndexAsc(1)).thenReturn(List.of());
        assertThrows(IllegalArgumentException.class, () -> service.previewExamSets(admin(), 1, null, null));
    }
    @Test void emptyBlueprintCanBeRead() {
        existingExam();
        when(blueprints.findByExamIdOrderByOrderIndexAsc(1)).thenReturn(List.of());
        assertTrue(service.getBlueprint(admin(), 1).isEmpty());
        verify(blueprints).findByExamIdOrderByOrderIndexAsc(1);
    }
    @Test void missingExamCannotBeRead() {
        when(exams.findById(1)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getBlueprint(admin(), 1));
    }
}
