package com.olp.service;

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
class StudentAiLearningServiceBatch47Test {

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


    @Test void askRequiresPromptAndCourse() {
        assertThrows(com.olp.exception.InvalidCredentialsException.class, () -> aiLearningService.askAssistant(null, null));
        assertThrows(IllegalArgumentException.class, () -> aiLearningService.askAssistant(student, null));
        assertThrows(IllegalArgumentException.class, () -> aiLearningService.askAssistant(student, new AiAskRequest(50, "  ", "GENERAL", null)));
        verifyNoInteractions(courseRepository, llmOrchestrationService);
    }
    @Test void summaryRejectsUnenrolledStudent() {
        when(courseRepository.findById(50)).thenReturn(Optional.of(course));
        assertThrows(AccessDeniedException.class, () -> aiLearningService.generateSummary(student, new AiSummaryRequest(50, null, null)));
        verifyNoInteractions(llmOrchestrationService);
    }
    @Test void summaryRequiresCourseAndUser() {
        assertThrows(com.olp.exception.InvalidCredentialsException.class, () -> aiLearningService.generateSummary(null, null));
        assertThrows(IllegalArgumentException.class, () -> aiLearningService.generateSummary(student, null));
    }
    @Test void questionExplanationRequiresQuestionId() {
        assertThrows(IllegalArgumentException.class, () -> aiLearningService.getQuestionExplanation(student, null, null));
        assertThrows(com.olp.exception.ResourceNotFoundException.class, () -> aiLearningService.getQuestionExplanation(student, 99, null));
    }
    @Test void ragValidatesRequestBeforeCallingLlm() {
        assertThrows(com.olp.exception.InvalidCredentialsException.class, () -> aiLearningService.askAssistantWithPdf(null, 50, "question", null, null, null));
        assertThrows(IllegalArgumentException.class, () -> aiLearningService.askAssistantWithPdf(student, null, "question", null, null, null));
        assertThrows(IllegalArgumentException.class, () -> aiLearningService.askAssistantWithPdf(student, 50, " ", null, null, null));
        verifyNoInteractions(llmOrchestrationService);
    }
    @Test void ragRejectsUnenrolledStudent() {
        when(courseRepository.findById(50)).thenReturn(Optional.of(course));
        assertThrows(AccessDeniedException.class, () -> aiLearningService.askAssistantWithPdf(student, 50, "question", null, null, null));
        verifyNoInteractions(llmOrchestrationService);
    }
    @Test void ragReportsMissingLecture() {
        when(courseRepository.findById(50)).thenReturn(Optional.of(course));
        when(enrollmentRepository.existsByStudentIdAndCourseId(10, 50)).thenReturn(true);
        assertThrows(com.olp.exception.ResourceNotFoundException.class, () -> aiLearningService.askAssistantWithPdf(student, 50, "question", 99, null, null));
        verifyNoInteractions(llmOrchestrationService);
    }
    @Test void ragUsesMockedModelAndLogsQuery() {
        when(courseRepository.findById(50)).thenReturn(Optional.of(course));
        when(enrollmentRepository.existsByStudentIdAndCourseId(10, 50)).thenReturn(true);
        RagAskResponse modelResult = new RagAskResponse();
        modelResult.setAnswer("A supervised learning method");
        when(llmOrchestrationService.askWithPdfRag("question", null, null, null, course.getTitle(), course.getTitle(), null)).thenReturn(modelResult);
        when(aiLearningQueryRepository.save(any(AiLearningQuery.class))).thenAnswer(i -> i.getArgument(0));
        RagAskResponse result = aiLearningService.askAssistantWithPdf(student, 50, " question ", null, null, null);
        assertSame(modelResult, result);
        verify(aiLearningQueryRepository).save(any(AiLearningQuery.class));
    }

}
