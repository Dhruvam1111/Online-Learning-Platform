package com.olp.service;
import org.springframework.test.util.ReflectionTestUtils;

import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentAiLearningServiceBatch72Test {

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private LectureRepository lectureRepository;

    @Mock
    private LectureMaterialRepository lectureMaterialRepository;

    @Mock
    private QuestionRepository questionRepository;

    @Mock
    private QuizAttemptAnswerRepository quizAttemptAnswerRepository;

    @Mock
    private ExamAttemptRepository examAttemptRepository;

    @Mock
    private AiLearningQueryRepository aiLearningQueryRepository;

    @Mock
    private LlmOrchestrationService llmOrchestrationService;

    @Mock
    private LessonRepository lessonRepository;

    @Mock
    private LectureNotesDocumentRepository notesDocumentRepository;

    @Mock
    private AiLectureSynthesisRepository synthesisRepository;

    @InjectMocks
    private StudentAiLearningService aiLearningService;

    private User student;
    private Course course;

    @BeforeEach
    void setUp() {
        student = new User();
        student.setId(10);
        student.setRole("student");

        course = new Course();
        course.setId(50);
        course.setTitle("Machine Learning Basics");
        course.setDescription("Introduction to ML algorithms and neural networks.");
    }
@Test void lessonContextIncludesTranscriptAndNotes() {
    Lesson lesson = new Lesson(); lesson.setId(71); lesson.setTitle("Gradient descent"); lesson.setContent("Gradient transcript");
    LectureNotesDocument notes = new LectureNotesDocument(); notes.setExtractedText("Gradient notes");
    when(courseRepository.findById(50)).thenReturn(Optional.of(course));
    when(enrollmentRepository.existsByStudentIdAndCourseId(10,50)).thenReturn(true);
    when(lessonRepository.findById(71)).thenReturn(Optional.of(lesson));
    when(notesDocumentRepository.findByLessonIdOrderByCreatedAtDesc(71)).thenReturn(List.of(notes));
    when(llmOrchestrationService.generateAssistantResponse(eq("Explain"),eq(course.getTitle()),eq("Gradient descent"),contains("Gradient notes"))).thenReturn("Explanation");
    when(llmOrchestrationService.generateFollowUps(eq("Explain"),eq("Gradient descent"),contains("Gradient transcript"))).thenReturn(List.of("Next step?"));
    when(aiLearningQueryRepository.save(any(AiLearningQuery.class))).thenAnswer(i -> i.getArgument(0));
    var result = aiLearningService.askAssistant(student,new AiAskRequest(50," Explain ","LESSON",71));
    assertEquals("Explanation",result.getResponse()); assertEquals("Gradient descent",result.getContextTitle());
    assertEquals(List.of("Next step?"),result.getSuggestedFollowUps());
    verify(aiLearningQueryRepository).save(any(AiLearningQuery.class));
}
@Test void materialContextRequiresCourseAssociation() {
    LectureMaterial material = new LectureMaterial(); material.setId(72); material.setTitle("Reference PDF"); material.setFileType("PDF");
    when(courseRepository.findById(50)).thenReturn(Optional.of(course));
    when(enrollmentRepository.existsByStudentIdAndCourseId(10,50)).thenReturn(true);
    when(lectureMaterialRepository.findByIdAndDeletedAtIsNull(72)).thenReturn(Optional.of(material));
    when(lectureMaterialRepository.existsByIdAndCourseId(72,50)).thenReturn(false);
    when(aiLearningQueryRepository.save(any(AiLearningQuery.class))).thenAnswer(i -> i.getArgument(0));
    var result = aiLearningService.askAssistant(student,new AiAskRequest(50,"Explain","MATERIAL",72));
    assertEquals(course.getTitle(),result.getContextTitle());
    verify(llmOrchestrationService).generateAssistantResponse(eq("Explain"),eq(course.getTitle()),eq(course.getTitle()),argThat(x -> !x.contains("Reference PDF")));
}
@Test void resolvesExplicitVideoIdAndYoutubeUrl() {
    assertEquals("abcdefghijk",ReflectionTestUtils.invokeMethod(aiLearningService,"resolveVideoId"," abcdefghijk ",null));
    assertEquals("abcdefghijk",ReflectionTestUtils.invokeMethod(aiLearningService,"resolveVideoId",null,"https://youtu.be/abcdefghijk"));
    assertNull(ReflectionTestUtils.invokeMethod(aiLearningService,"resolveVideoId"," "," "));
    assertNull(ReflectionTestUtils.invokeMethod(aiLearningService,"resolveVideoId",null,"https://example.com"));
}
}
