package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import com.olp.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.mock.web.MockMultipartFile;
import org.mockito.ArgumentCaptor;
import java.util.*;
import java.time.*;
import java.sql.ResultSet;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class LectureContextPyramidServiceBatch226Test {

    final LessonRepository lessons=mock(LessonRepository.class); final LectureNotesDocumentRepository notes=mock(LectureNotesDocumentRepository.class); final CoursePrerequisiteRepository prerequisites=mock(CoursePrerequisiteRepository.class);
    final LectureContextPyramidService service=new LectureContextPyramidService(lessons,notes,prerequisites);
    final Course course=mock(Course.class); final Lesson lesson=new Lesson();
    void setup(){when(course.getId()).thenReturn(226);CourseModule module=new CourseModule();module.setId(1);module.setCourse(course);CourseSection section=new CourseSection();section.setId(2);section.setModule(module);lesson.setId(3);lesson.setSection(section);lesson.setTitle(null);lesson.setDurationMinutes(null);lesson.setContent(null);when(lessons.findById(3)).thenReturn(Optional.of(lesson));when(prerequisites.findByCourseIdOrderByIdAsc(226)).thenReturn(List.of());}
    @Test void defaultsWhenLessonNotInSyllabusAndExplicitNotesMissing(){setup();when(course.getLearningOutcomesList()).thenReturn(null);when(lessons.findByCourseId(226)).thenReturn(List.of());when(notes.findById(9)).thenReturn(Optional.empty());var result=service.assembleContextPyramid(3,9,null,null,null,null);Map<?,?> trajectory=(Map<?,?>)result.get("trajectory");assertEquals("Lesson 3",trajectory.get("lesson_title"));assertEquals(45,trajectory.get("estimated_duration_minutes"));assertEquals(1,trajectory.get("lesson_index"));assertEquals("",result.get("transcript_text"));assertEquals("",result.get("extracted_notes_text"));}
    @Test void nullExtractedTextAndEmptyObjectivesUseFallbacks(){setup();when(course.getLearningOutcomesList()).thenReturn(List.of());when(lessons.findByCourseId(226)).thenReturn(List.of(lesson));LectureNotesDocument doc=mock(LectureNotesDocument.class);when(notes.findById(9)).thenReturn(Optional.of(doc));when(notes.findByLessonIdOrderByCreatedAtDesc(3)).thenReturn(List.of(doc));var explicit=service.assembleContextPyramid(3,9,"Spoken",null,4,false);var automatic=service.assembleContextPyramid(3,null,"Spoken",null,4,false);assertEquals("",explicit.get("extracted_notes_text"));assertEquals("",automatic.get("extracted_notes_text"));assertEquals(List.of("Lesson 3"),((Map<?,?>)automatic.get("course")).get("syllabus_outline"));}

}
