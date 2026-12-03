package com.olp.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.olp.dto.GradingPolicy;
import com.olp.dto.QuestionAnswerSubmission;
import com.olp.dto.QuestionEvaluationResult;
import com.olp.dto.QuizEvaluationSummary;
import com.olp.dto.QuizSubmissionRequest;
import com.olp.dto.SaveAnswerRequest;
import com.olp.entity.Course;
import com.olp.entity.EvaluationStatus;
import com.olp.entity.Question;
import com.olp.entity.QuestionType;
import com.olp.entity.Quiz;
import com.olp.entity.QuizAttempt;
import com.olp.entity.QuizAttemptAnswer;
import com.olp.entity.QuizAttemptStatus;
import com.olp.entity.QuizQuestion;
import com.olp.entity.User;
import com.olp.repository.EnrollmentRepository;
import com.olp.repository.QuizAttemptAnswerRepository;
import com.olp.repository.QuizAttemptRepository;
import com.olp.repository.QuizQuestionRepository;
import com.olp.repository.QuizRepository;
import com.olp.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class QuizAttemptServiceBranchCoverageTest {

    @Mock private QuizRepository quizRepository;
    @Mock private QuizQuestionRepository quizQuestionRepository;
    @Mock private QuizAttemptRepository quizAttemptRepository;
    @Mock private EnrollmentRepository enrollmentRepository;
    @Mock private UserRepository userRepository;
    @Mock private QuizService quizService;
    @Mock private AutoGradingService autoGradingService;
    @Mock private QuizAttemptAnswerRepository quizAttemptAnswerRepository;
    @Mock private MasteryService masteryService;

    private QuizAttemptService service;
    private QuizAttemptService noAnswerRepoService;

    private User student;
    private User instructor;
    private Course course;
    private Quiz quiz;
    private Question q1;
    private QuizAttempt attempt;

    @BeforeEach
    void setUp() {
        service = new QuizAttemptService(
                quizRepository, quizQuestionRepository, quizAttemptRepository,
                enrollmentRepository, userRepository, quizService,
                autoGradingService, quizAttemptAnswerRepository);
        service.setMasteryService(masteryService);
        service.setClock(Clock.fixed(Instant.parse("2026-06-01T10:00:00Z"), ZoneOffset.UTC));

        noAnswerRepoService = new QuizAttemptService(
                quizRepository, quizQuestionRepository, quizAttemptRepository,
                enrollmentRepository, userRepository, quizService);
        noAnswerRepoService.setClock(null);

        student = new User("Stu", "stu@olp.com", "pw", "student");
        student.setId(1);
        instructor = new User("Inst", "inst@olp.com", "pw", "instructor");
        instructor.setId(2);

        course = new Course();
        course.setId(10);
        course.setInstructor(instructor);

        quiz = new Quiz();
        quiz.setId(20);
        quiz.setCourse(course);
        quiz.setTotalMarks(BigDecimal.TEN);
        quiz.setPassingMarks(BigDecimal.valueOf(5));
        quiz.setNumericTolerance(BigDecimal.valueOf(0.5));
        quiz.setShowCorrectAnswers(true);
        quiz.setFeedbackReleased(true);

        q1 = new Question();
        q1.setId(100);
        q1.setQuestionText("Q1?");
        q1.setQuestionType(QuestionType.MULTIPLE_CHOICE);
        q1.setCorrectAnswer("A");

        attempt = new QuizAttempt(quiz, student, 1,
                LocalDateTime.of(2026, 6, 1, 9, 50),
                LocalDateTime.of(2027, 6, 1, 10, 30));
        attempt.setId(500);
        attempt.setStatus(QuizAttemptStatus.IN_PROGRESS);

        when(quizAttemptRepository.findByIdAndQuizId(500, 20)).thenReturn(Optional.of(attempt));
        when(quizAttemptRepository.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void submitQuizAttempt_policyMasteryAndNullRepoBranches() {
        QuizQuestion qqNull = new QuizQuestion();
        qqNull.setId(1);
        qqNull.setQuestion(null);
        QuizQuestion qqValid = new QuizQuestion();
        qqValid.setId(2);
        qqValid.setQuestion(q1);
        qqValid.setOrderIndex(1);

        when(quizQuestionRepository.findByQuizIdOrderByOrderIndexAsc(20)).thenReturn(List.of(qqNull, qqValid));

        QuizEvaluationSummary sum = new QuizEvaluationSummary();
        QuestionEvaluationResult r1 = new QuestionEvaluationResult(
                100, QuestionType.MULTIPLE_CHOICE, EvaluationStatus.CORRECT, null, null, "A", "A", null, "Good", false);
        QuestionEvaluationResult rOrphan = new QuestionEvaluationResult(
                999, QuestionType.MULTIPLE_CHOICE, EvaluationStatus.INCORRECT, BigDecimal.ZERO, BigDecimal.ONE, "B", "A", null, "Bad", false);
        sum.setResults(List.of(r1, rOrphan));
        sum.setTotalAwardedMarks(BigDecimal.ZERO);

        when(autoGradingService.evaluateQuizSubmission(eq(quiz), any(), any(), any())).thenReturn(sum);

        QuizSubmissionRequest req = new QuizSubmissionRequest();
        req.setAnswers(List.of(new QuestionAnswerSubmission(100, "A")));
        GradingPolicy policy = new GradingPolicy();
        policy.setCustomTolerance(null);
        req.setPolicy(policy);

        // policy != null, customTolerance == null, numericTolerance > 0; masteryService with null max/awarded
        assertNotNull(service.submitQuizAttempt(student, 20, 500, req));
        verify(masteryService).recordOutcome(eq(student), eq(q1), eq(BigDecimal.ZERO.setScale(4)), isNull());

        // Reset attempt to IN_PROGRESS, test customTolerance != null and noAnswerRepoService
        when(quizQuestionRepository.findByQuizIdOrderByOrderIndexAsc(20)).thenReturn(List.of(qqValid));
        attempt.setStatus(QuizAttemptStatus.IN_PROGRESS);
        policy.setCustomTolerance(BigDecimal.ONE);
        assertNotNull(noAnswerRepoService.submitQuizAttempt(student, 20, 500, req));

        // Reset attempt, test empty answers list
        attempt.setStatus(QuizAttemptStatus.IN_PROGRESS);
        req.setAnswers(Collections.emptyList());
        assertNotNull(service.submitQuizAttempt(student, 20, 500, req));
    }

    @Test
    void getQuizAttemptStatus_submittedNotExpired() {
        attempt.setStatus(QuizAttemptStatus.SUBMITTED);
        assertEquals("SUBMITTED", service.getQuizAttemptStatus(student, 20, 500).getStatus());
    }

    @Test
    void getAttemptEvaluation_allStatusAndVisibilityBranches() {
        quiz.setFeedbackReleased(null);
        quiz.setTotalMarks(null);
        quiz.setResultsWithheld(false);
        attempt.setIsPublished(true);
        attempt.setGrader(null);

        // No answer repo -> empty list
        assertNotNull(noAnswerRepoService.getAttemptEvaluation(student, 20, 500));

        // Build answers covering all EvaluationStatus branches
        QuizAttemptAnswer aCorrect = new QuizAttemptAnswer(attempt, q1, "A", BigDecimal.TEN, BigDecimal.TEN, EvaluationStatus.CORRECT, "ok", LocalDateTime.now());
        QuizAttemptAnswer aPartial = new QuizAttemptAnswer(attempt, q1, "B", BigDecimal.ONE, BigDecimal.TEN, EvaluationStatus.PARTIALLY_CORRECT, "part", LocalDateTime.now());
        QuizAttemptAnswer aManual = new QuizAttemptAnswer(attempt, q1, "C", BigDecimal.ZERO, BigDecimal.TEN, EvaluationStatus.MANUAL_GRADING_REQUIRED, "man", LocalDateTime.now());
        QuizAttemptAnswer aUnpub = new QuizAttemptAnswer(attempt, q1, "D", BigDecimal.valueOf(5), BigDecimal.TEN, EvaluationStatus.EVALUATED_UNPUBLISHED, "unpub", LocalDateTime.now());
        QuizAttemptAnswer aPubFull = new QuizAttemptAnswer(attempt, q1, "E", BigDecimal.TEN, BigDecimal.TEN, EvaluationStatus.PUBLISHED, "pubFull", LocalDateTime.now());
        QuizAttemptAnswer aPubPart = new QuizAttemptAnswer(attempt, q1, "F", BigDecimal.ONE, BigDecimal.TEN, EvaluationStatus.PUBLISHED, "pubPart", LocalDateTime.now());
        QuizAttemptAnswer aPubZero = new QuizAttemptAnswer(attempt, q1, "G", BigDecimal.ZERO, BigDecimal.TEN, EvaluationStatus.PUBLISHED, "pubZero", LocalDateTime.now());
        QuizAttemptAnswer aPubNull = new QuizAttemptAnswer(attempt, q1, "H", null, null, EvaluationStatus.PUBLISHED, "pubNull", LocalDateTime.now());
        QuizAttemptAnswer aUnans = new QuizAttemptAnswer(attempt, q1, null, BigDecimal.ZERO, BigDecimal.TEN, EvaluationStatus.UNANSWERED, "unans", LocalDateTime.now());
        QuizAttemptAnswer aInvalid = new QuizAttemptAnswer(attempt, q1, "X", BigDecimal.ZERO, BigDecimal.TEN, EvaluationStatus.INVALID_SUBMISSION, "inv", LocalDateTime.now());
        QuizAttemptAnswer aNullStatus = new QuizAttemptAnswer(attempt, q1, "Y", BigDecimal.ZERO, BigDecimal.TEN, null, "null", LocalDateTime.now());

        when(quizAttemptAnswerRepository.findByAttemptId(500)).thenReturn(List.of(
                aCorrect, aPartial, aManual, aUnpub, aPubFull, aPubPart, aPubZero, aPubNull, aUnans, aInvalid, aNullStatus));

        // As student with feedbackReleased = null (true)
        QuizEvaluationSummary stuSum = service.getAttemptEvaluation(student, 20, 500);
        assertEquals(11, stuSum.getResults().size());

        // As instructor (covers EVALUATED_UNPUBLISHED switch branch directly & non-student branch)
        QuizEvaluationSummary instSum = service.getAttemptEvaluation(instructor, 20, 500);
        assertEquals(11, instSum.getResults().size());
    }

    @Test
    void getAttemptQuestionsAndSaveAnswer_allBranches() {
        QuizQuestion qqNull = new QuizQuestion();
        qqNull.setId(1);
        qqNull.setQuestion(null);

        Question qNoType = new Question();
        qNoType.setId(101);
        qNoType.setQuestionText("Q2");
        qNoType.setQuestionType(null);
        qNoType.setNumericalTolerance(BigDecimal.ZERO);
        qNoType.setNegativeMarks(null);

        QuizQuestion qqNoMarks = new QuizQuestion();
        qqNoMarks.setId(2);
        qqNoMarks.setQuestion(qNoType);
        qqNoMarks.setMarks(null);
        qqNoMarks.setNegativeMarks(null);

        quiz.setNumericTolerance(null);
        when(quizQuestionRepository.findByQuizIdOrderByOrderIndexAsc(20)).thenReturn(List.of(qqNull, qqNoMarks));

        // getAttemptQuestions with noAnswerRepoService and quiz.numericTolerance == null
        var dtos = noAnswerRepoService.getAttemptQuestions(student, 20, 500);
        assertEquals(1, dtos.size());
        assertNull(dtos.get(0).getQuestionType());
        assertEquals(BigDecimal.ZERO, dtos.get(0).getNumericalTolerance());

        // getAttemptQuestions when status != IN_PROGRESS
        attempt.setStatus(QuizAttemptStatus.SUBMITTED);
        assertThrows(IllegalStateException.class, () -> service.getAttemptQuestions(student, 20, 500));

        // saveAttemptAnswer with null answer repo & qqNull skipped
        attempt.setStatus(QuizAttemptStatus.IN_PROGRESS);
        SaveAnswerRequest saveReq = new SaveAnswerRequest();
        saveReq.setQuestionId(101);
        saveReq.setSelectedAnswer("Ans");
        assertDoesNotThrow(() -> noAnswerRepoService.saveAttemptAnswer(student, 20, 500, saveReq));
    }
}
