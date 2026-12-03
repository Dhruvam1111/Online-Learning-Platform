package com.olp.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import com.olp.dto.AiAskRequest;
import com.olp.dto.AiAskResponse;
import com.olp.dto.AiSummaryRequest;
import com.olp.dto.AiSummaryResponse;
import com.olp.dto.QuestionExplanationResponse;
import com.olp.dto.RagAskResponse;
import com.olp.dto.ResourceRecommendationResponse;
import com.olp.dto.WeakTopicsResponse;
import com.olp.entity.AiLearningQuery;
import com.olp.entity.AiLectureSynthesis;
import com.olp.entity.Course;
import com.olp.entity.EvaluationStatus;
import com.olp.entity.ExamAttempt;
import com.olp.entity.Lecture;
import com.olp.entity.LectureMaterial;
import com.olp.entity.LectureNotesDocument;
import com.olp.entity.Lesson;
import com.olp.entity.Question;
import com.olp.entity.QuizAttemptAnswer;
import com.olp.entity.User;
import com.olp.repository.AiLearningQueryRepository;
import com.olp.repository.AiLectureSynthesisRepository;
import com.olp.repository.CourseRepository;
import com.olp.repository.EnrollmentRepository;
import com.olp.repository.ExamAttemptRepository;
import com.olp.repository.LectureMaterialRepository;
import com.olp.repository.LectureNotesDocumentRepository;
import com.olp.repository.LectureRepository;
import com.olp.repository.LessonRepository;
import com.olp.repository.QuestionRepository;
import com.olp.repository.QuizAttemptAnswerRepository;

@ExtendWith(MockitoExtension.class)
class StudentAiLearningServiceBranchCoverageTest {

    @Mock private CourseRepository courseRepository;
    @Mock private EnrollmentRepository enrollmentRepository;
    @Mock private LectureRepository lectureRepository;
    @Mock private LectureMaterialRepository lectureMaterialRepository;
    @Mock private QuestionRepository questionRepository;
    @Mock private QuizAttemptAnswerRepository quizAttemptAnswerRepository;
    @Mock private ExamAttemptRepository examAttemptRepository;
    @Mock private AiLearningQueryRepository aiLearningQueryRepository;
    @Mock private LlmOrchestrationService llmOrchestrationService;
    @Mock private LessonRepository lessonRepository;
    @Mock private LectureNotesDocumentRepository notesDocumentRepository;
    @Mock private AiLectureSynthesisRepository synthesisRepository;
    @Mock private AiQuotaAndByokService aiQuotaAndByokService;

    private StudentAiLearningService fullService;
    private StudentAiLearningService minimalService;

    private User student;
    private User instructor;
    private Course course;

    @BeforeEach
    void setUp() {
        fullService = new StudentAiLearningService(
                courseRepository, enrollmentRepository, lectureRepository, lectureMaterialRepository,
                questionRepository, quizAttemptAnswerRepository, examAttemptRepository, aiLearningQueryRepository,
                llmOrchestrationService, lessonRepository, notesDocumentRepository, synthesisRepository
        );
        ReflectionTestUtils.setField(fullService, "aiQuotaAndByokService", aiQuotaAndByokService);

        minimalService = new StudentAiLearningService(
                courseRepository, enrollmentRepository, lectureRepository, lectureMaterialRepository,
                questionRepository, quizAttemptAnswerRepository, examAttemptRepository, aiLearningQueryRepository
        );

        student = new User();
        student.setId(10);
        student.setRole("STUDENT");

        instructor = new User();
        instructor.setId(20);
        instructor.setRole("INSTRUCTOR");

        course = new Course();
        course.setId(100);
        course.setTitle("Algorithms");
        course.setDescription("   ");
        course.setLearningOutcomes("[]");

        lenient().when(aiLearningQueryRepository.save(any(AiLearningQuery.class))).thenAnswer(inv -> {
            AiLearningQuery q = inv.getArgument(0);
            q.setId(1);
            return q;
        });
    }

    @Test
    void askAssistant_validationAndContextBranches() {
        AiAskRequest nullCourseReq = new AiAskRequest();
        assertThrows(IllegalArgumentException.class, () -> fullService.askAssistant(student, null));
        assertThrows(IllegalArgumentException.class, () -> fullService.askAssistant(student, nullCourseReq));

        AiAskRequest nullPromptReq = new AiAskRequest();
        nullPromptReq.setCourseId(100);
        assertThrows(IllegalArgumentException.class, () -> fullService.askAssistant(student, nullPromptReq));

        when(courseRepository.findById(100)).thenReturn(Optional.of(course));
        when(enrollmentRepository.existsByStudentIdAndCourseId(10, 100)).thenReturn(true);

        // LECTURE context where lecture is null
        AiAskRequest lecNullReq = new AiAskRequest();
        lecNullReq.setCourseId(100);
        lecNullReq.setContextType("LECTURE");
        lecNullReq.setContextId(55);
        lecNullReq.setPrompt("Explain");
        when(lectureRepository.findByIdAndCourseId(55, 100)).thenReturn(Optional.empty());
        when(llmOrchestrationService.generateAssistantResponse(any(), any(), any(), any())).thenReturn("   ");
        when(llmOrchestrationService.generateFollowUps(any(), any(), any())).thenReturn(Collections.emptyList());
        when(aiQuotaAndByokService.authorizeAndResolveByok(student, "gemini"))
                .thenReturn(Optional.of("key"));

        AiAskResponse r1 = fullService.askAssistant(student, lecNullReq);
        assertNotNull(r1.getResponse());
        assertFalse(r1.getSuggestedFollowUps().isEmpty());

        // LECTURE context with materials and non-blank LLM reply
        Lecture lec = new Lecture();
        lec.setId(56);
        lec.setTitle("Trees");
        LectureMaterial mat = new LectureMaterial();
        mat.setId(77);
        mat.setTitle("Slides");
        mat.setFileType("PDF");
        when(lectureRepository.findByIdAndCourseId(56, 100)).thenReturn(Optional.of(lec));
        when(lectureMaterialRepository.findByLectureIdAndDeletedAtIsNullOrderByOrderIndexAscIdAsc(56))
                .thenReturn(List.of(mat));
        when(llmOrchestrationService.generateAssistantResponse(any(), any(), any(), any())).thenReturn("LLM Answer");
        when(llmOrchestrationService.generateFollowUps(any(), any(), any())).thenReturn(List.of("Q1"));

        lecNullReq.setContextId(56);
        AiAskResponse r2 = fullService.askAssistant(instructor, lecNullReq);
        assertEquals("LLM Answer", r2.getResponse());
        assertEquals(List.of("Q1"), r2.getSuggestedFollowUps());

        // LESSON context: minimalService (lessonRepository == null) vs fullService (lesson null, lesson with notes/synthesis)
        AiAskRequest lessonReq = new AiAskRequest();
        lessonReq.setCourseId(100);
        lessonReq.setContextType("LESSON");
        lessonReq.setContextId(88);
        lessonReq.setPrompt("Explain lesson");
        minimalService.askAssistant(instructor, lessonReq);

        when(lessonRepository.findById(88)).thenReturn(Optional.empty());
        fullService.askAssistant(instructor, lessonReq);

        Lesson lesson = new Lesson();
        lesson.setId(88);
        lesson.setTitle("L1");
        lesson.setContent("   ");
        LectureNotesDocument noteDoc = new LectureNotesDocument();
        noteDoc.setExtractedText("   ");
        when(lessonRepository.findById(88)).thenReturn(Optional.of(lesson));
        when(notesDocumentRepository.findByLessonIdOrderByCreatedAtDesc(88)).thenReturn(List.of(noteDoc));
        when(synthesisRepository.findPublishedByLessonId(88)).thenReturn(Collections.emptyList());
        fullService.askAssistant(instructor, lessonReq);

        lesson.setContent("Lesson transcript");
        noteDoc.setExtractedText("Extracted notes");
        AiLectureSynthesis syn = new AiLectureSynthesis();
        syn.setExecutiveSummary("Summary");
        when(synthesisRepository.findPublishedByLessonId(88)).thenReturn(List.of(syn));
        fullService.askAssistant(instructor, lessonReq);

        // MATERIAL context: not in course vs in course
        AiAskRequest matReq = new AiAskRequest();
        matReq.setCourseId(100);
        matReq.setContextType("MATERIAL");
        matReq.setContextId(77);
        matReq.setPrompt("Explain material");
        when(lectureMaterialRepository.findByIdAndDeletedAtIsNull(77)).thenReturn(Optional.of(mat));
        when(lectureMaterialRepository.existsByIdAndCourseId(77, 100)).thenReturn(false);
        fullService.askAssistant(instructor, matReq);

        when(lectureMaterialRepository.existsByIdAndCourseId(77, 100)).thenReturn(true);
        fullService.askAssistant(instructor, matReq);

        // MATERIAL with null contextId, LECTURE with null contextId, LESSON with null contextId
        matReq.setContextId(null);
        fullService.askAssistant(instructor, matReq);

        AiAskRequest lecNoId = new AiAskRequest();
        lecNoId.setCourseId(100);
        lecNoId.setContextType("LECTURE");
        lecNoId.setPrompt("Explain");
        fullService.askAssistant(instructor, lecNoId);

        AiAskRequest lessonNoId = new AiAskRequest();
        lessonNoId.setCourseId(100);
        lessonNoId.setContextType("LESSON");
        lessonNoId.setPrompt("Explain");
        fullService.askAssistant(instructor, lessonNoId);

        // LECTURE with empty materials, learningOutcomes non-empty, and user with null id
        course.setLearningOutcomes("[\"Outcome 1\"]");
        when(lectureMaterialRepository.findByLectureIdAndDeletedAtIsNullOrderByOrderIndexAscIdAsc(56))
                .thenReturn(Collections.emptyList());
        User noIdInst = new User();
        noIdInst.setId(null);
        noIdInst.setRole("INSTRUCTOR");
        fullService.askAssistant(noIdInst, lecNullReq);

        // LESSON with empty notes and null extractedText, and synthesisRepository == null
        when(notesDocumentRepository.findByLessonIdOrderByCreatedAtDesc(88)).thenReturn(Collections.emptyList());
        fullService.askAssistant(instructor, lessonReq);
        noteDoc.setExtractedText(null);
        when(notesDocumentRepository.findByLessonIdOrderByCreatedAtDesc(88)).thenReturn(List.of(noteDoc));
        StudentAiLearningService noSynService = new StudentAiLearningService(
                courseRepository, enrollmentRepository, lectureRepository, lectureMaterialRepository,
                questionRepository, quizAttemptAnswerRepository, examAttemptRepository, aiLearningQueryRepository,
                llmOrchestrationService, lessonRepository, notesDocumentRepository, null
        );
        noSynService.askAssistant(instructor, lessonReq);

        // MATERIAL not found (null)
        when(lectureMaterialRepository.findByIdAndDeletedAtIsNull(77)).thenReturn(Optional.empty());
        matReq.setContextId(77);
        fullService.askAssistant(instructor, matReq);
    }

    @Test
    void generateSummary_branches() {
        AiSummaryRequest nullCourseReq = new AiSummaryRequest();
        assertThrows(IllegalArgumentException.class, () -> fullService.generateSummary(student, null));
        assertThrows(IllegalArgumentException.class, () -> fullService.generateSummary(student, nullCourseReq));

        when(courseRepository.findById(100)).thenReturn(Optional.of(course));
        course.setDescription("Desc");

        AiSummaryRequest req = new AiSummaryRequest();
        req.setCourseId(100);
        req.setLectureId(10);
        Lecture lec = new Lecture();
        lec.setId(10);
        lec.setTitle("Lec 10");
        when(lectureRepository.findByIdAndCourseId(10, 100)).thenReturn(Optional.of(lec));
        when(lectureMaterialRepository.findByLectureIdAndDeletedAtIsNullOrderByOrderIndexAscIdAsc(10))
                .thenReturn(Collections.emptyList());
        AiSummaryResponse llmResp = new AiSummaryResponse();
        llmResp.setSummary("From LLM");
        when(llmOrchestrationService.generateContextualSummary(eq(100), eq("LECTURE"), eq(10), eq("Lec 10"), any()))
                .thenReturn(llmResp);

        AiSummaryResponse res = fullService.generateSummary(instructor, req);
        assertEquals("From LLM", res.getSummary());

        // blank description + null description + minimalService (llmOrchestrationService == null)
        course.setDescription("   ");
        minimalService.generateSummary(instructor, req);
        course.setDescription(null);
        AiSummaryResponse minRes = minimalService.generateSummary(instructor, req);
        assertNotNull(minRes.getSummary());
    }

    @Test
    void explainQuestion_attemptBranches() {
        Question q = new Question();
        q.setId(1);
        q.setQuestionText("Q?");
        when(questionRepository.findByIdWithDetails(1)).thenReturn(Optional.of(q));

        when(examAttemptRepository.findById(5)).thenReturn(Optional.empty());
        QuestionExplanationResponse r1 = fullService.getQuestionExplanation(student, 1, 5);
        assertEquals("See rubric", r1.getCorrectAnswer());

        ExamAttempt attemptNoStudent = new ExamAttempt();
        attemptNoStudent.setId(6);
        attemptNoStudent.setStudent(null);
        when(examAttemptRepository.findById(6)).thenReturn(Optional.of(attemptNoStudent));
        assertThrows(AccessDeniedException.class, () -> fullService.getQuestionExplanation(student, 1, 6));

        ExamAttempt attemptSameStudent = new ExamAttempt();
        attemptSameStudent.setId(7);
        attemptSameStudent.setStudent(student);
        when(examAttemptRepository.findById(7)).thenReturn(Optional.of(attemptSameStudent));
        assertNotNull(fullService.getQuestionExplanation(student, 1, 7));
    }

    @Test
    void identifyWeakTopics_andRecommendResources_branches() {
        when(courseRepository.findById(100)).thenReturn(Optional.of(course));

        Question qStrong = new Question();
        qStrong.setTopic("Arrays");
        QuizAttemptAnswer aStrong = new QuizAttemptAnswer();
        aStrong.setQuestion(qStrong);
        aStrong.setEvaluationStatus(EvaluationStatus.INCORRECT);
        aStrong.setAwardedMarks(BigDecimal.ONE); // > 0 counts as correct -> 100% STRONG

        Question qModerate = new Question();
        qModerate.setTopic("Trees");
        QuizAttemptAnswer aMod1 = new QuizAttemptAnswer();
        aMod1.setQuestion(qModerate);
        aMod1.setEvaluationStatus(EvaluationStatus.CORRECT);
        QuizAttemptAnswer aMod2 = new QuizAttemptAnswer();
        aMod2.setQuestion(qModerate);
        aMod2.setEvaluationStatus(EvaluationStatus.CORRECT);
        QuizAttemptAnswer aMod3 = new QuizAttemptAnswer();
        aMod3.setQuestion(qModerate);
        aMod3.setEvaluationStatus(EvaluationStatus.INCORRECT);
        aMod3.setAwardedMarks(BigDecimal.ZERO); // 66.7% MODERATE

        QuizAttemptAnswer aNullQuestion = new QuizAttemptAnswer();
        aNullQuestion.setQuestion(null);
        aNullQuestion.setEvaluationStatus(EvaluationStatus.INCORRECT); // General -> 0% WEAK

        Question qBlankTopic = new Question();
        qBlankTopic.setTopic("   ");
        QuizAttemptAnswer aBlankTopic = new QuizAttemptAnswer();
        aBlankTopic.setQuestion(qBlankTopic);
        aBlankTopic.setEvaluationStatus(EvaluationStatus.INCORRECT);

        Question qNullTopic = new Question();
        qNullTopic.setTopic(null);
        QuizAttemptAnswer aNullTopic = new QuizAttemptAnswer();
        aNullTopic.setQuestion(qNullTopic);
        aNullTopic.setEvaluationStatus(EvaluationStatus.INCORRECT);
        aNullTopic.setAwardedMarks(null);

        when(quizAttemptAnswerRepository.findStudentAnswersByCourse(10, 100))
                .thenReturn(Arrays.asList(aStrong, aMod1, aMod2, aMod3, aNullQuestion, aBlankTopic, aNullTopic));

        WeakTopicsResponse weak = fullService.identifyWeakTopics(student, 100);
        assertEquals(List.of("General"), weak.getWeakTopics());

        // Recommend resources: >3 lectures, >3 materials (some null, some non-matching), >5 questions
        Lecture lNull = null;
        Lecture lNoTitle = new Lecture();
        Lecture l1 = new Lecture(); l1.setId(1); l1.setTitle("General Intro 1");
        Lecture l2 = new Lecture(); l2.setId(2); l2.setTitle("General Intro 2");
        Lecture l3 = new Lecture(); l3.setId(3); l3.setTitle("General Intro 3");
        Lecture l4 = new Lecture(); l4.setId(4); l4.setTitle("General Intro 4");
        when(lectureRepository.findByCourseIdOrderByOrderIndexAsc(100))
                .thenReturn(Arrays.asList(lNull, lNoTitle, l1, l2, l3, l4));

        LectureMaterial mNull = null;
        LectureMaterial mNoTitle = new LectureMaterial();
        LectureMaterial m1 = new LectureMaterial(); m1.setId(1); m1.setTitle("General Mat"); m1.setFileUrl("/m1");
        LectureMaterial m2 = new LectureMaterial(); m2.setId(2); m2.setTitle("Other Mat 2"); m2.setFileUrl("/m2");
        LectureMaterial m3 = new LectureMaterial(); m3.setId(3); m3.setTitle("Other Mat 3"); m3.setFileUrl("/m3");
        LectureMaterial m4 = new LectureMaterial(); m4.setId(4); m4.setTitle("Other Mat 4"); m4.setFileUrl("/m4");
        when(lectureMaterialRepository.findActiveMaterialsByCourseId(100))
                .thenReturn(Arrays.asList(mNull, mNoTitle, m1, m2, m3, m4));

        Question pq1 = new Question(); pq1.setId(1); pq1.setQuestionText("Q1"); pq1.setDifficulty(null);
        Question pq2 = new Question(); pq2.setId(2); pq2.setQuestionText("Q2"); pq2.setDifficulty("HARD");
        Question pq3 = new Question(); pq3.setId(3); pq3.setQuestionText("Q3");
        Question pq4 = new Question(); pq4.setId(4); pq4.setQuestionText("Q4");
        Question pq5 = new Question(); pq5.setId(5); pq5.setQuestionText("Q5");
        Question pq6 = new Question(); pq6.setId(6); pq6.setQuestionText("Q6");
        when(questionRepository.findByCourseIdAndTopicAndDifficulty(100, "General", null))
                .thenReturn(Arrays.asList(pq1, pq2, pq3, pq4, pq5, pq6));

        ResourceRecommendationResponse rec = fullService.recommendLearningResources(student, 100);
        assertEquals(3, rec.getRecommendedLectures().size());
        assertEquals(3, rec.getRecommendedMaterials().size());
        assertEquals(5, rec.getRecommendedPracticeQuestions().size());

        // >3 matching materials (skips fallback loop) + empty weakTopics fallback
        LectureMaterial mm1 = new LectureMaterial(); mm1.setId(11); mm1.setTitle("General M1");
        LectureMaterial mm2 = new LectureMaterial(); mm2.setId(12); mm2.setTitle("General M2");
        LectureMaterial mm3 = new LectureMaterial(); mm3.setId(13); mm3.setTitle("General M3");
        LectureMaterial mm4 = new LectureMaterial(); mm4.setId(14); mm4.setTitle("General M4");
        when(lectureMaterialRepository.findActiveMaterialsByCourseId(100))
                .thenReturn(Arrays.asList(mm1, mm2, mm3, mm4));
        assertEquals(3, fullService.recommendLearningResources(student, 100).getRecommendedMaterials().size());

        when(quizAttemptAnswerRepository.findStudentAnswersByCourse(10, 100)).thenReturn(Collections.emptyList());
        when(lectureMaterialRepository.findActiveMaterialsByCourseId(100))
                .thenReturn(Arrays.asList(mm1, mm2, mm3, mm4));
        assertEquals(3, fullService.recommendLearningResources(student, 100).getRecommendedMaterials().size());
    }

    @Test
    void askWithPdfRag_branches() throws Exception {
        assertThrows(IllegalArgumentException.class, () -> fullService.askAssistantWithPdf(student, 100, null, null, null, null));
        assertThrows(IllegalArgumentException.class, () -> fullService.askAssistantWithPdf(student, 100, "   ", null, null, null));
        when(courseRepository.findById(100)).thenReturn(Optional.of(course));

        MultipartFile emptyFile = mock(MultipartFile.class);
        when(emptyFile.isEmpty()).thenReturn(true);

        MultipartFile badFile = mock(MultipartFile.class);
        when(badFile.isEmpty()).thenReturn(false);
        when(badFile.getOriginalFilename()).thenReturn("bad.pdf");
        when(badFile.getBytes()).thenThrow(new IOException("corrupt"));
        assertThrows(IllegalArgumentException.class,
                () -> fullService.askAssistantWithPdf(instructor, 100, "What is this?", null, null, badFile));

        // Lesson context with minimalService=null vs fullService with lesson + fallback
        Lesson lesson = new Lesson();
        lesson.setId(90);
        lesson.setTitle("Lesson 90");
        lesson.setContent("Transcript");
        lesson.setContentUrl("https://youtu.be/dQw4w9WgXcQ");
        when(lessonRepository.findById(90)).thenReturn(Optional.of(lesson));
        RagAskResponse ragLlm = new RagAskResponse();
        ragLlm.setAnswer(null);
        when(llmOrchestrationService.askWithPdfRag(any(), any(), any(), eq("dQw4w9WgXcQ"), eq("Lesson 90"), any(), eq("Transcript")))
                .thenReturn(ragLlm);
        when(llmOrchestrationService.generateFollowUps(any(), any(), any())).thenReturn(List.of("F1"));

        RagAskResponse r1 = fullService.askAssistantWithPdf(instructor, 100, "Explain", null, 90, emptyFile);
        assertNull(r1.getAnswer());

        // Course fallback with null lectures and minimalService (llmOrchestrationService == null)
        when(lectureRepository.findByCourseIdOrderByOrderIndexAsc(100)).thenReturn(null);
        RagAskResponse r2 = minimalService.askAssistantWithPdf(instructor, 100, "Explain", null, null, null);
        assertEquals("DETERMINISTIC_FALLBACK", r2.getMode());

        // Course fallback with non-empty lecture having blank videoId and invalid url
        Lecture lec = new Lecture();
        lec.setId(11);
        lec.setTitle("L11");
        lec.setVideoId("   ");
        lec.setYoutubeUrl("https://example.com/no-id");
        when(lectureRepository.findByCourseIdOrderByOrderIndexAsc(100)).thenReturn(List.of(lec));
        RagAskResponse r3 = minimalService.askAssistantWithPdf(instructor, 100, "Explain", null, 90, null);
        assertEquals("DETERMINISTIC_FALLBACK", r3.getMode());
    }
}
