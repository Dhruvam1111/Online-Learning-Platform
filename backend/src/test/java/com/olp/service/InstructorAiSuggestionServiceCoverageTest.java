package com.olp.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.exception.InvalidCredentialsException;
import com.olp.exception.ResourceNotFoundException;
import com.olp.repository.*;
import com.olp.service.InstructorAiProvider.QuestionSuggestionResult;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.TestingAuthenticationToken;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class InstructorAiSuggestionServiceCoverageTest {

    private final InstructorAiProvider aiProvider = mock(InstructorAiProvider.class);
    private final CourseRepository courseRepo = mock(CourseRepository.class);
    private final CourseInstructorRepository ciRepo = mock(CourseInstructorRepository.class);
    private final LessonRepository lessonRepo = mock(LessonRepository.class);
    private final LectureRepository lectureRepo = mock(LectureRepository.class);
    private final LectureNotesDocumentRepository notesRepo = mock(LectureNotesDocumentRepository.class);
    private final QuestionRepository qRepo = mock(QuestionRepository.class);
    private final QuizRepository quizRepo = mock(QuizRepository.class);
    private final QuizQuestionRepository qqRepo = mock(QuizQuestionRepository.class);
    private final UserRepository userRepo = mock(UserRepository.class);

    private InstructorAiSuggestionService service(ObjectMapper mapper) {
        return new InstructorAiSuggestionService(
                aiProvider, courseRepo, ciRepo, lessonRepo, lectureRepo, notesRepo,
                qRepo, quizRepo, qqRepo, userRepo, mapper);
    }

    @Test
    void resolveUserValidationAndSuggestionEdgeCases() {
        InstructorAiSuggestionService svc = service(new ObjectMapper());

        assertThrows(InvalidCredentialsException.class, () -> svc.resolveUser(null));
        assertThrows(InvalidCredentialsException.class, () -> svc.resolveUser(new TestingAuthenticationToken(null, null)));

        User inst = new User();
        inst.setId(1);
        inst.setRole("instructor");
        inst.setAccountStatus("active");
        assertSame(inst, svc.resolveUser(new TestingAuthenticationToken(inst, null)));

        when(userRepo.findByEmail("i@test.com")).thenReturn(Optional.of(inst));
        assertSame(inst, svc.resolveUser(new TestingAuthenticationToken("i@test.com", null)));
        when(userRepo.findByEmail("missing")).thenReturn(Optional.empty());
        assertThrows(InvalidCredentialsException.class, () -> svc.resolveUser(new TestingAuthenticationToken("missing", null)));

        User student = new User();
        student.setId(2);
        student.setRole("student");
        assertThrows(AccessDeniedException.class, () -> svc.suggestQuestions(student, 1, new AiQuestionSuggestionRequest()));

        User suspended = new User();
        suspended.setId(3);
        suspended.setRole("instructor");
        suspended.setAccountStatus("suspended");
        assertThrows(AccessDeniedException.class, () -> svc.suggestQuestions(suspended, 1, new AiQuestionSuggestionRequest()));

        AiQuestionSuggestionRequest req = new AiQuestionSuggestionRequest();
        when(courseRepo.findById(99)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> svc.suggestQuestions(inst, 99, req));

        Course deleted = new Course();
        deleted.setId(98);
        deleted.setDeleted(true);
        when(courseRepo.findById(98)).thenReturn(Optional.of(deleted));
        assertThrows(ResourceNotFoundException.class, () -> svc.suggestQuestions(inst, 98, req));

        Course c = new Course();
        c.setId(10);
        c.setInstructor(student);
        when(courseRepo.findById(10)).thenReturn(Optional.of(c));
        when(ciRepo.existsByCourseIdAndInstructorId(10, 1)).thenReturn(false);
        assertThrows(AccessDeniedException.class, () -> svc.suggestQuestions(inst, 10, req));

        // Admin access + unsupported questionType + normalizeDifficulty fallback
        User admin = new User();
        admin.setId(4);
        admin.setRole("admin");
        req.setQuestionTypes(Arrays.asList(" ", null, "BAD_TYPE"));
        assertThrows(IllegalArgumentException.class, () -> svc.suggestQuestions(admin, 10, req));

        req.setQuestionTypes(List.of("TRUE_FALSE"));
        req.setDifficulty("SUPER_HARD");
        req.setLessonId(5);
        Lesson lesson = new Lesson();
        lesson.setId(5);
        lesson.setTitle("Trees");
        when(lessonRepo.findById(5)).thenReturn(Optional.of(lesson));
        when(notesRepo.findByLessonIdOrderByCreatedAtDesc(5)).thenReturn(List.of());
        when(aiProvider.suggestQuizQuestions(any())).thenReturn(new QuestionSuggestionResult(List.of(), "FALLBACK", true, "n"));
        assertNotNull(svc.suggestQuestions(admin, 10, req));
    }

    @Test
    void getDraftAndReviewDraftCoverAllEditsAndErrors() throws Exception {
        ObjectMapper badMapper = mock(ObjectMapper.class);
        when(badMapper.writeValueAsString(any())).thenThrow(new JsonProcessingException("err") {});
        InstructorAiSuggestionService svc = service(badMapper);

        User admin = new User();
        admin.setId(1);
        admin.setRole("admin");
        Course c = new Course();
        c.setId(10);
        c.setInstructor(admin);
        when(courseRepo.findById(10)).thenReturn(Optional.of(c));

        AiQuestionDraftDto d1 = new AiQuestionDraftDto();
        d1.setQuestionText("Q1");
        d1.setQuestionType("MULTIPLE_CHOICE");
        d1.setOptions(List.of("A", "B"));
        d1.setCorrectAnswer("A");

        when(aiProvider.suggestQuizQuestions(any())).thenReturn(new QuestionSuggestionResult(List.of(d1), "FLASK_AI", false, null));

        AiQuestionSuggestionRequest sReq = new AiQuestionSuggestionRequest();
        sReq.setDifficulty(" ");
        AiQuestionSuggestionResponse sResp = svc.suggestQuestions(admin, 10, sReq);
        String draftId = sResp.getDrafts().get(0).getDraftId();

        assertNotNull(svc.getDraft(admin, draftId));
        assertThrows(IllegalArgumentException.class, () -> svc.getDraft(admin, null));
        assertThrows(IllegalArgumentException.class, () -> svc.getDraft(admin, " "));
        assertThrows(ResourceNotFoundException.class, () -> svc.getDraft(admin, "missing"));

        // Review with all edit fields + invalid targetType + invalid questionType + BANK target
        AiQuestionReviewRequest badTarget = new AiQuestionReviewRequest();
        badTarget.setDecision("ACCEPT");
        badTarget.setTargetType("INVALID");
        assertThrows(IllegalArgumentException.class, () -> svc.reviewDraft(admin, draftId, badTarget));

        AiQuestionReviewRequest badQType = new AiQuestionReviewRequest();
        badQType.setDecision("EDIT");
        badQType.setQuestionType("ESSAY");
        assertThrows(IllegalArgumentException.class, () -> svc.reviewDraft(admin, draftId, badQType));

        AiQuestionReviewRequest fullEdit = new AiQuestionReviewRequest();
        fullEdit.setDecision("EDIT");
        fullEdit.setQuestionText("Updated Q1");
        fullEdit.setQuestionType("NUMERICAL");
        fullEdit.setOptions(List.of());
        fullEdit.setCorrectAnswer("42");
        fullEdit.setNumericalTolerance(BigDecimal.ONE);
        fullEdit.setGradingRubric("rubric");
        fullEdit.setExplanation("exp");
        fullEdit.setDifficulty("HARD");
        fullEdit.setTopic("Math");
        fullEdit.setDefaultMarks(BigDecimal.TEN);
        fullEdit.setNegativeMarks(BigDecimal.ZERO);
        fullEdit.setReviewerNotes("ok");
        assertEquals("DRAFT", svc.reviewDraft(admin, draftId, fullEdit).getReviewStatus());

        // ACCEPT into BANK (with serializeOptions hitting empty options and exception on non-empty options)
        when(qRepo.save(any())).thenAnswer(i -> {
            Question q = i.getArgument(0);
            q.setId(55);
            return q;
        });
        AiQuestionReviewRequest acceptBank = new AiQuestionReviewRequest();
        acceptBank.setDecision("ACCEPT");
        acceptBank.setTargetType("BANK");
        acceptBank.setOptions(List.of("X"));
        assertTrue(svc.reviewDraft(admin, draftId, acceptBank).isPersisted());

        // Already accepted throws
        assertThrows(IllegalStateException.class, () -> svc.reviewDraft(admin, draftId, acceptBank));

        // Invalid decision
        AiQuestionReviewRequest badDec = new AiQuestionReviewRequest();
        badDec.setDecision("MAYBE");
        assertThrows(IllegalArgumentException.class, () -> svc.reviewDraft(admin, draftId, badDec));

        // Lecture + notesDocs + transcriptText + notesText + REJECT + QUIZ errors
        Lecture lec = new Lecture();
        lec.setId(7);
        Course c10 = new Course();
        c10.setId(10);
        lec.setCourse(c10);
        lec.setTitle("Lec 7");
        lec.setVideoId("vid7");
        when(lectureRepo.findById(7)).thenReturn(Optional.of(lec));
        LectureNotesDocument doc = new LectureNotesDocument();
        doc.setExtractedText("Extracted notes");
        when(notesRepo.findByLessonIdOrderByCreatedAtDesc(5)).thenReturn(List.of(doc));

        Lesson l5 = new Lesson();
        l5.setId(5);
        l5.setTitle("L5");
        l5.setContent("Lesson body");
        when(lessonRepo.findById(5)).thenReturn(Optional.of(l5));

        AiQuestionDraftDto d2 = new AiQuestionDraftDto();
        d2.setQuestionText("Q2");
        d2.setQuestionType("DESCRIPTIVE");
        when(aiProvider.suggestQuizQuestions(any())).thenReturn(new QuestionSuggestionResult(List.of(d2), "FLASK_AI", false, null));

        AiQuestionSuggestionRequest fullReq = new AiQuestionSuggestionRequest();
        fullReq.setLessonId(5);
        fullReq.setLectureId(7);
        fullReq.setTranscriptText("Transcript");
        fullReq.setNotesText("Notes");
        fullReq.setTopic("CustomTopic");
        String d2Id = svc.suggestQuestions(admin, 10, fullReq).getDrafts().get(0).getDraftId();

        // QUIZ target validation: missing quizId, missing quiz, wrong course
        AiQuestionReviewRequest quizMissingId = new AiQuestionReviewRequest();
        quizMissingId.setDecision("ACCEPT");
        quizMissingId.setTargetType("QUIZ");
        assertThrows(IllegalArgumentException.class, () -> svc.reviewDraft(admin, d2Id, quizMissingId));

        quizMissingId.setQuizId(999);
        when(quizRepo.findById(999)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> svc.reviewDraft(admin, d2Id, quizMissingId));

        Quiz wrongCourseQuiz = new Quiz();
        Course otherCourse = new Course();
        otherCourse.setId(88);
        wrongCourseQuiz.setCourse(otherCourse);
        when(quizRepo.findById(999)).thenReturn(Optional.of(wrongCourseQuiz));
        assertThrows(IllegalArgumentException.class, () -> svc.reviewDraft(admin, d2Id, quizMissingId));

        // REJECT then try ACCEPT
        AiQuestionReviewRequest rejectReq = new AiQuestionReviewRequest();
        rejectReq.setDecision("REJECT");
        assertEquals("REJECTED", svc.reviewDraft(admin, d2Id, rejectReq).getReviewStatus());
        assertThrows(IllegalStateException.class, () -> svc.reviewDraft(admin, d2Id, acceptBank));
    }
}
