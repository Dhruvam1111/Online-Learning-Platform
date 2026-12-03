package com.olp.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.olp.dto.AiQuestionDraftDto;
import com.olp.dto.AiQuestionReviewDecisionResponse;
import com.olp.dto.AiQuestionReviewRequest;
import com.olp.dto.AiQuestionSuggestionRequest;
import com.olp.dto.AiQuestionSuggestionResponse;
import com.olp.entity.Course;
import com.olp.entity.CourseModule;
import com.olp.entity.CourseSection;
import com.olp.entity.Lecture;
import com.olp.entity.LectureNotesDocument;
import com.olp.entity.Lesson;
import com.olp.entity.Question;
import com.olp.entity.Quiz;
import com.olp.entity.QuizQuestion;
import com.olp.entity.User;
import com.olp.exception.InvalidCredentialsException;
import com.olp.repository.CourseInstructorRepository;
import com.olp.repository.CourseRepository;
import com.olp.repository.LectureNotesDocumentRepository;
import com.olp.repository.LectureRepository;
import com.olp.repository.LessonRepository;
import com.olp.repository.QuestionRepository;
import com.olp.repository.QuizQuestionRepository;
import com.olp.repository.QuizRepository;
import com.olp.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class InstructorAiSuggestionServiceBranchCoverageTest {

    @Mock private InstructorAiProvider aiProvider;
    @Mock private CourseRepository courseRepository;
    @Mock private CourseInstructorRepository courseInstructorRepository;
    @Mock private LessonRepository lessonRepository;
    @Mock private LectureRepository lectureRepository;
    @Mock private LectureNotesDocumentRepository notesDocumentRepository;
    @Mock private QuestionRepository questionRepository;
    @Mock private QuizRepository quizRepository;
    @Mock private QuizQuestionRepository quizQuestionRepository;
    @Mock private UserRepository userRepository;

    private InstructorAiSuggestionService service;
    private User instructor;
    private User admin;
    private Course course;

    @BeforeEach
    void setUp() {
        service = new InstructorAiSuggestionService(
                aiProvider, courseRepository, courseInstructorRepository, lessonRepository,
                lectureRepository, notesDocumentRepository, questionRepository, quizRepository,
                quizQuestionRepository, userRepository, new ObjectMapper()
        );
        instructor = new User();
        instructor.setId(10);
        instructor.setRole("INSTRUCTOR");
        instructor.setAccountStatus("active");

        admin = new User();
        admin.setId(1);
        admin.setRole("ADMIN");
        admin.setAccountStatus("active");

        course = new Course();
        course.setId(100);
        course.setTitle("Java");
        course.setInstructor(instructor);
        when(courseRepository.findById(100)).thenReturn(Optional.of(course));
        when(questionRepository.save(any(Question.class))).thenAnswer(inv -> {
            Question q = inv.getArgument(0);
            q.setId(500);
            return q;
        });
        when(quizQuestionRepository.save(any(QuizQuestion.class))).thenAnswer(inv -> {
            QuizQuestion qq = inv.getArgument(0);
            qq.setId(600);
            return qq;
        });
    }

    @Test
    void suggestQuestions_allContextAndProviderBranches() {
        assertThrows(InvalidCredentialsException.class, () -> service.suggestQuestions(null, 100, null));
        User noId = new User();
        assertThrows(InvalidCredentialsException.class, () -> service.suggestQuestions(noId, 100, null));
        assertThrows(IllegalArgumentException.class, () -> service.suggestQuestions(instructor, null, null));

        // Course with null instructor, co-instructor access, null request, null provider result
        course.setInstructor(null);
        when(courseInstructorRepository.existsByCourseIdAndInstructorId(100, 10)).thenReturn(true);
        when(aiProvider.suggestQuizQuestions(any())).thenReturn(null);
        AiQuestionSuggestionResponse rNull = service.suggestQuestions(instructor, 100, null);
        assertEquals("UNKNOWN", rNull.getMode());
        assertFalse(rNull.isDegraded());

        // Non-owner, non-co-instructor denied; admin allowed
        when(courseInstructorRepository.existsByCourseIdAndInstructorId(100, 10)).thenReturn(false);
        assertThrows(AccessDeniedException.class, () -> service.suggestQuestions(instructor, 100, null));
        assertEquals("UNKNOWN", service.suggestQuestions(admin, 100, null).getMode());

        course.setInstructor(instructor);

        // Lesson with null section, section with null module, module with null course, blank content, null docs
        Lesson lNoSec = new Lesson(); lNoSec.setId(1); lNoSec.setTitle("L1"); lNoSec.setContent("   ");
        when(lessonRepository.findById(1)).thenReturn(Optional.of(lNoSec));
        when(notesDocumentRepository.findByLessonIdOrderByCreatedAtDesc(1)).thenReturn(null);

        AiQuestionSuggestionRequest req1 = new AiQuestionSuggestionRequest();
        req1.setLessonId(1);
        req1.setTranscriptText("   ");
        req1.setNotesText("   ");
        req1.setTopic("   ");
        req1.setDifficulty("   ");
        req1.setQuestionTypes(null);
        service.suggestQuestions(instructor, 100, req1);

        // Lesson with section->module(null course), docs with null & blank & non-blank extractedText
        CourseSection sec = new CourseSection();
        CourseModule mod = new CourseModule();
        sec.setModule(mod);
        lNoSec.setSection(sec);
        lNoSec.setContent(null);
        LectureNotesDocument docNullText = new LectureNotesDocument(); docNullText.setExtractedText(null);
        LectureNotesDocument docBlankText = new LectureNotesDocument(); docBlankText.setExtractedText("   ");
        when(notesDocumentRepository.findByLessonIdOrderByCreatedAtDesc(1))
                .thenReturn(Arrays.asList(null, docNullText, docBlankText));

        // Lecture with null course, blank draft topic, non-null defaultMarks & negativeMarks
        Lecture lec = new Lecture(); lec.setId(2); lec.setTitle("Lec 2"); lec.setCourse(null);
        when(lectureRepository.findById(2)).thenReturn(Optional.of(lec));
        req1.setLectureId(2);
        req1.setDifficulty("UNKNOWN");
        AiQuestionDraftDto d1 = new AiQuestionDraftDto();
        d1.setTopic("   ");
        d1.setDefaultMarks(BigDecimal.TEN);
        d1.setNegativeMarks(BigDecimal.ONE);
        when(aiProvider.suggestQuizQuestions(any())).thenReturn(
                new InstructorAiProvider.QuestionSuggestionResult(List.of(d1), "LLM", false, "ok"));
        AiQuestionSuggestionResponse r2 = service.suggestQuestions(instructor, 100, req1);
        assertEquals("Lec 2", r2.getDrafts().get(0).getTopic());

        // Difficulty EASY / HARD and null drafts list
        req1.setDifficulty("EASY");
        when(aiProvider.suggestQuizQuestions(any())).thenReturn(
                new InstructorAiProvider.QuestionSuggestionResult(null, "LLM", true, null));
        assertTrue(service.suggestQuestions(instructor, 100, req1).getDrafts().isEmpty());
        req1.setDifficulty("HARD");
        assertTrue(service.suggestQuestions(instructor, 100, req1).getDrafts().isEmpty());

        // Lesson belonging to wrong course & Lecture belonging to wrong course
        Course other = new Course(); other.setId(999);
        mod.setCourse(other);
        assertThrows(IllegalArgumentException.class, () -> service.suggestQuestions(instructor, 100, req1));
        req1.setLessonId(null);
        lec.setCourse(other);
        assertThrows(IllegalArgumentException.class, () -> service.suggestQuestions(instructor, 100, req1));
    }

    @Test
    void reviewDraft_allBranches() {
        AiQuestionDraftDto d1 = new AiQuestionDraftDto();
        d1.setQuestionText("What is Java?");
        d1.setQuestionType("DESCRIPTIVE");
        d1.setTopic("Basics");
        d1.setDifficulty("MEDIUM");
        when(aiProvider.suggestQuizQuestions(any())).thenReturn(
                new InstructorAiProvider.QuestionSuggestionResult(List.of(d1), "LLM", false, null));

        AiQuestionSuggestionResponse sug = service.suggestQuestions(instructor, 100, new AiQuestionSuggestionRequest());
        String draftId = sug.getDrafts().get(0).getDraftId();

        assertThrows(IllegalArgumentException.class, () -> service.reviewDraft(instructor, draftId, null));
        AiQuestionReviewRequest blankDec = new AiQuestionReviewRequest();
        blankDec.setDecision("   ");
        assertThrows(IllegalArgumentException.class, () -> service.reviewDraft(instructor, draftId, blankDec));

        // EDIT with blank questionType & blank difficulty
        AiQuestionReviewRequest editReq = new AiQuestionReviewRequest();
        editReq.setDecision("EDIT");
        editReq.setQuestionType("   ");
        editReq.setDifficulty("   ");
        editReq.setOptions(Collections.emptyList());
        assertEquals("DRAFT", service.reviewDraft(instructor, draftId, editReq).getReviewStatus());

        // ACCEPT with null/blank questionText
        AiQuestionReviewRequest blankTextAccept = new AiQuestionReviewRequest();
        blankTextAccept.setDecision("ACCEPT");
        blankTextAccept.setQuestionText("   ");
        assertThrows(IllegalArgumentException.class, () -> service.reviewDraft(instructor, draftId, blankTextAccept));

        // ACCEPT into QUIZ when quiz has null course vs wrong course vs matching course, null marks/tolerance, DESCRIPTIVE
        Quiz quiz = new Quiz();
        quiz.setId(77);
        quiz.setCourse(null);
        when(quizRepository.findById(77)).thenReturn(Optional.of(quiz));
        when(quizQuestionRepository.findByQuizIdOrderByOrderIndexAsc(77)).thenReturn(Collections.emptyList());

        AiQuestionReviewRequest acceptQuiz = new AiQuestionReviewRequest();
        acceptQuiz.setDecision("ACCEPT");
        acceptQuiz.setTargetType("   ");
        acceptQuiz.setQuizId(77);
        acceptQuiz.setQuestionText("Explain OOP");
        acceptQuiz.setDefaultMarks(null);
        acceptQuiz.setNegativeMarks(null);
        acceptQuiz.setNumericalTolerance(null);
        // Clear defaultMarks/negativeMarks on staged draft by using fresh draft with null marks:
        AiQuestionReviewDecisionResponse res = service.reviewDraft(instructor, draftId, acceptQuiz);
        assertTrue(res.isPersisted());
        assertEquals("QUIZ", res.getTargetType());

        // Reject a second draft, then try EDIT on REJECTED draft
        AiQuestionSuggestionResponse sug2 = service.suggestQuestions(instructor, 100, new AiQuestionSuggestionRequest());
        String draftId2 = sug2.getDrafts().get(0).getDraftId();
        AiQuestionReviewRequest rejectReq = new AiQuestionReviewRequest();
        rejectReq.setDecision("REJECT");
        service.reviewDraft(instructor, draftId2, rejectReq);
        assertThrows(IllegalStateException.class, () -> service.reviewDraft(instructor, draftId2, editReq));

        // Quiz belonging to another course throws
        AiQuestionSuggestionResponse sug3 = service.suggestQuestions(instructor, 100, new AiQuestionSuggestionRequest());
        String draftId3 = sug3.getDrafts().get(0).getDraftId();
        Course other = new Course(); other.setId(999);
        quiz.setCourse(other);
        assertThrows(IllegalArgumentException.class, () -> service.reviewDraft(instructor, draftId3, acceptQuiz));
    }
}
