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

class LectureContextPyramidServiceBatch60Test {
    private final LessonRepository lessons = mock(LessonRepository.class);
    private final LectureNotesDocumentRepository notes = mock(LectureNotesDocumentRepository.class);
    private final CoursePrerequisiteRepository prerequisites = mock(CoursePrerequisiteRepository.class);
    private final LectureContextPyramidService service = new LectureContextPyramidService(lessons, notes, prerequisites);

    @Test void incompleteHierarchyRejected() {
        Lesson incomplete = mock(Lesson.class);
        when(lessons.findById(2)).thenReturn(Optional.of(incomplete));
        assertThrows(IllegalStateException.class, () -> service.assembleContextPyramid(2, null, null, null, null, null));
        verifyNoInteractions(notes, prerequisites);
    }
    private Lesson lesson(int id, String title) {
        Lesson lesson = mock(Lesson.class);
        when(lesson.getId()).thenReturn(id);
        when(lesson.getTitle()).thenReturn(title);
        return lesson;
    }
    @Test void contextUsesNeighborLessonsAndAttachedNotes() {
        Lesson current = lesson(2, "Current");
        CourseSection section = mock(CourseSection.class);
        CourseModule module = mock(CourseModule.class);
        Course course = mock(Course.class);
        when(current.getSection()).thenReturn(section);
        when(section.getModule()).thenReturn(module);
        when(module.getCourse()).thenReturn(course);
        when(course.getId()).thenReturn(10);
        when(lessons.findById(2)).thenReturn(Optional.of(current));
        Lesson before = lesson(1, "Before");
        Lesson after = lesson(3, "After");
        when(lessons.findByCourseId(10)).thenReturn(List.of(before, current, after));
        when(prerequisites.findByCourseIdOrderByIdAsc(10)).thenReturn(List.of());
        LectureNotesDocument document = mock(LectureNotesDocument.class);
        when(document.getExtractedText()).thenReturn("Attached notes");
        when(notes.findByLessonIdOrderByCreatedAtDesc(2)).thenReturn(List.of(document));
        Map<String,Object> result = service.assembleContextPyramid(2, null, "Spoken text", null, null, null);
        assertEquals("Spoken text", result.get("transcript_text"));
        assertEquals("Attached notes", result.get("extracted_notes_text"));
        assertEquals(5, result.get("question_count"));
        assertEquals(true, result.get("include_flashcards"));
        Map<?,?> trajectory = (Map<?,?>) result.get("trajectory");
        assertEquals(List.of("Before"), trajectory.get("preceding_context"));
        assertEquals(List.of("After"), trajectory.get("succeeding_boundary"));
        assertEquals(2, trajectory.get("lesson_index"));
        when(notes.findByLessonIdOrderByCreatedAtDesc(2)).thenReturn(List.of());
        when(current.getContent()).thenReturn("Lesson text");
        Map<String,Object> fallback = service.assembleContextPyramid(2, null, " ", null, 8, false);
        assertEquals("Lesson text", fallback.get("transcript_text"));
        assertEquals("", fallback.get("extracted_notes_text"));
        assertEquals(8, fallback.get("question_count"));
        assertEquals(false, fallback.get("include_flashcards"));
    }
}
