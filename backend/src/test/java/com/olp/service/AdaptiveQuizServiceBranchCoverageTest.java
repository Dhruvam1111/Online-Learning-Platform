package com.olp.service;

import com.olp.dto.AdaptiveAnswerRequest;
import com.olp.dto.QuestionEvaluationResult;
import com.olp.entity.*;
import com.olp.exception.ResourceNotFoundException;
import com.olp.repository.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AdaptiveQuizServiceBranchCoverageTest {

    private final AdaptiveQuizSessionRepository sessionRepo = mock(AdaptiveQuizSessionRepository.class);
    private final AdaptiveServedQuestionRepository servedRepo = mock(AdaptiveServedQuestionRepository.class);
    private final QuestionRepository qRepo = mock(QuestionRepository.class);
    private final QuestionStatsRepository statsRepo = mock(QuestionStatsRepository.class);
    private final CourseRepository courseRepo = mock(CourseRepository.class);
    private final EnrollmentRepository enrollRepo = mock(EnrollmentRepository.class);
    private final QuizRepository quizRepo = mock(QuizRepository.class);
    private final QuizAttemptRepository attemptRepo = mock(QuizAttemptRepository.class);
    private final QuizAttemptAnswerRepository answerRepo = mock(QuizAttemptAnswerRepository.class);
    private final AutoGradingService gradingSvc = mock(AutoGradingService.class);
    private final MasteryService masterySvc = mock(MasteryService.class);

    private AdaptiveQuizService service(AutoGradingService gs) {
        return new AdaptiveQuizService(
                sessionRepo, servedRepo, qRepo, statsRepo, courseRepo, enrollRepo,
                quizRepo, attemptRepo, answerRepo, gs, masterySvc);
    }

    @Test
    void startSessionCoversAllBranches() {
        AdaptiveQuizService svc = service(null);
        User inst = new User();
        inst.setId(1);
        inst.setRole("instructor");

        when(courseRepo.findById(99)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> svc.startSession(inst, 99, 5));

        Course c = new Course();
        c.setId(10);
        when(courseRepo.findById(10)).thenReturn(Optional.of(c));

        Quiz exam = new Quiz();
        exam.setId(1);
        exam.setIsExam(true);
        Quiz practice = new Quiz();
        practice.setId(2);
        practice.setIsExam(false);
        when(quizRepo.findByCourseIdAndStatusOrderByCreatedAtDesc(10, QuizStatus.PUBLISHED))
                .thenReturn(List.of(exam, practice));
        when(attemptRepo.save(any())).thenAnswer(i -> i.getArgument(0));
        when(sessionRepo.save(any())).thenAnswer(i -> i.getArgument(0));

        assertEquals(10, svc.startSession(inst, 10, null).getTargetLength());
        assertEquals(10, svc.startSession(inst, 10, 0).getTargetLength());
        assertEquals(5, svc.startSession(inst, 10, 5).getTargetLength());
    }

    @Test
    void getNextQuestionCoversPoolDiversityScoringAndErrors() {
        AdaptiveQuizService svc = service(gradingSvc);
        User stu = new User();
        stu.setId(2);

        when(sessionRepo.findByIdAndStudentId(99, 2)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> svc.getNextQuestion(stu, 99));

        Course c = new Course();
        c.setId(10);
        AdaptiveQuizSession session = new AdaptiveQuizSession();
        session.setId(1);
        session.setCourse(c);
        session.setStatus("IN_PROGRESS");
        when(sessionRepo.findByIdAndStudentId(1, 2)).thenReturn(Optional.of(session));

        // 1) Empty eligible candidates -> ResourceNotFoundException
        Question manualOnly = new Question();
        manualOnly.setId(1);
        manualOnly.setRequiresManualGrading(true);
        when(servedRepo.findBySessionIdOrderByOrderIndex(1)).thenReturn(List.of());
        when(qRepo.findAdaptiveEligibleQuestionsByCourseId(10)).thenReturn(List.of(manualOnly));
        assertThrows(ResourceNotFoundException.class, () -> svc.getNextQuestion(stu, 1));

        // 2) History with null question & question with subtopic; 150+ candidates
        Subtopic sub1 = new Subtopic();
        sub1.setId(101);
        sub1.setName("S1");
        Subtopic sub2 = new Subtopic();
        sub2.setId(102);
        sub2.setName("S2");

        Question prevQ = new Question();
        prevQ.setId(500);
        QuestionSubtopic prevQs = new QuestionSubtopic(prevQ, sub1, BigDecimal.ONE, "MANUAL");
        prevQ.setSubtopics(List.of(prevQs));

        AdaptiveServedQuestion sqNull = new AdaptiveServedQuestion();
        sqNull.setQuestion(null);
        AdaptiveServedQuestion sqPrev = new AdaptiveServedQuestion();
        sqPrev.setQuestion(prevQ);
        when(servedRepo.findBySessionIdOrderByOrderIndex(1)).thenReturn(List.of(sqNull, sqPrev));

        StudentSubtopicMastery mNullSub = new StudentSubtopicMastery();
        mNullSub.setSubtopic(null);
        StudentSubtopicMastery m1 = new StudentSubtopicMastery();
        m1.setSubtopic(sub1);
        m1.setTheta(BigDecimal.ONE);
        m1.setAttempts(3);
        StudentSubtopicMastery m2 = new StudentSubtopicMastery();
        m2.setSubtopic(sub2);
        m2.setTheta(BigDecimal.ZERO);
        m2.setAttempts(2);
        when(masterySvc.getStudentMasteryForCourse(2, 10)).thenReturn(List.of(mNullSub, m1, m2));
        when(masterySvc.computeRecallProbability(eq(m1), any())).thenReturn(0.9); // WEAK_TAGS
        when(masterySvc.computeRecallProbability(eq(m2), any())).thenReturn(0.2); // DUE_REVIEW

        List<Question> bigPool = new ArrayList<>();
        // Question with null subtopics & non-empty history (coverage = 0.5)
        Question qNoSub = new Question();
        qNoSub.setId(1000);
        qNoSub.setQuestionType(QuestionType.MULTIPLE_CHOICE);
        qNoSub.setSubtopics(null);
        bigPool.add(qNoSub);

        for (int i = 1; i <= 155; i++) {
            Question q = new Question();
            q.setId(i);
            q.setQuestionType(QuestionType.MULTIPLE_CHOICE);
            q.setQuestionText("Q" + i);
            if (i == 1) {
                QuestionSubtopic qsNullSub = new QuestionSubtopic();
                qsNullSub.setSubtopic(null);
                QuestionSubtopic qsHighRecall = new QuestionSubtopic(q, sub1, null, "MANUAL");
                q.setSubtopics(List.of(qsNullSub, qsHighRecall));
            } else if (i == 2) {
                q.setSubtopics(List.of(new QuestionSubtopic(q, sub2, BigDecimal.ONE, "MANUAL")));
            } else {
                q.setSubtopics(List.of(new QuestionSubtopic(q, sub1, BigDecimal.ONE, "MANUAL")));
            }
            bigPool.add(q);
        }
        when(qRepo.findAdaptiveEligibleQuestionsByCourseId(10)).thenReturn(bigPool);
        assertNotNull(svc.getNextQuestion(stu, 1));

        // 3) diverseCandidates empty (all share lastDominantSubtopicId) -> falls back to candidates
        when(servedRepo.findBySessionIdOrderByOrderIndex(1)).thenReturn(List.of(sqPrev));
        Question qSameSub = new Question();
        qSameSub.setId(777);
        qSameSub.setQuestionType(QuestionType.TRUE_FALSE);
        qSameSub.setSubtopics(List.of(new QuestionSubtopic(qSameSub, sub1, BigDecimal.ONE, "MANUAL")));
        when(qRepo.findAdaptiveEligibleQuestionsByCourseId(10)).thenReturn(List.of(qSameSub));
        assertNotNull(svc.getNextQuestion(stu, 1));
    }

    @Test
    void submitAnswerAndCompleteSessionCoverAllBranches() {
        AdaptiveQuizService svc = service(gradingSvc);
        User stu = new User();
        stu.setId(2);
        Course c = new Course();
        c.setId(10);

        when(sessionRepo.findByIdAndStudentId(99, 2)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> svc.submitAnswer(stu, 99, new AdaptiveAnswerRequest()));
        assertThrows(ResourceNotFoundException.class, () -> svc.completeSession(stu, 99));

        AdaptiveQuizSession session = new AdaptiveQuizSession();
        session.setId(1);
        session.setCourse(c);
        session.setQuestionsServed(1);
        session.setTargetLength(5);
        session.setAttempt(null);
        when(sessionRepo.findByIdAndStudentId(1, 2)).thenReturn(Optional.of(session));

        AdaptiveAnswerRequest missingQ = new AdaptiveAnswerRequest();
        missingQ.setQuestionId(404);
        when(qRepo.findById(404)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> svc.submitAnswer(stu, 1, missingQ));

        Question q = new Question();
        q.setId(10);
        when(qRepo.findById(10)).thenReturn(Optional.of(q));

        // eval with null maxMarks and null awardedMarks, done = false
        QuestionEvaluationResult evalNulls = new QuestionEvaluationResult();
        evalNulls.setStatus(EvaluationStatus.INCORRECT);
        when(gradingSvc.evaluateQuestion(eq(q), any())).thenReturn(evalNulls);
        AdaptiveAnswerRequest req = new AdaptiveAnswerRequest();
        req.setQuestionId(10);
        req.setSubmittedAnswer("B");
        assertFalse(svc.submitAnswer(stu, 1, req).isSessionCompleted());

        // eval with zero maxMarks, done = true, attempt == null
        QuestionEvaluationResult evalZero = new QuestionEvaluationResult();
        evalZero.setStatus(EvaluationStatus.INCORRECT);
        evalZero.setAwardedMarks(BigDecimal.ZERO);
        evalZero.setMaxMarks(BigDecimal.ZERO);
        when(gradingSvc.evaluateQuestion(eq(q), any())).thenReturn(evalZero);
        session.setQuestionsServed(5);
        assertTrue(svc.submitAnswer(stu, 1, req).isSessionCompleted());

        // completeSession with attempt != null, answers == null, then answers with null & non-null marks
        QuizAttempt attempt = new QuizAttempt();
        attempt.setId(50);
        attempt.setSubmittedAt(LocalDateTime.now());
        session.setAttempt(attempt);
        when(answerRepo.findByAttemptId(50)).thenReturn(null);
        assertEquals("COMPLETED", svc.completeSession(stu, 1).getStatus());

        QuizAttemptAnswer aNull = new QuizAttemptAnswer();
        aNull.setAwardedMarks(null);
        QuizAttemptAnswer aVal = new QuizAttemptAnswer();
        aVal.setAwardedMarks(BigDecimal.TEN);
        when(answerRepo.findByAttemptId(50)).thenReturn(List.of(aNull, aVal));
        assertEquals("COMPLETED", svc.completeSession(stu, 1).getStatus());
    }
}
