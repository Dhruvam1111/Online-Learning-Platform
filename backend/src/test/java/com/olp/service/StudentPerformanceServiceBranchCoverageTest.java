package com.olp.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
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
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import com.olp.dto.CourseProgressResponse;
import com.olp.entity.Assignment;
import com.olp.entity.AssignmentSubmission;
import com.olp.entity.Course;
import com.olp.entity.Enrollment;
import com.olp.entity.Exam;
import com.olp.entity.ExamAttempt;
import com.olp.entity.Question;
import com.olp.entity.Quiz;
import com.olp.entity.QuizAttempt;
import com.olp.entity.QuizAttemptAnswer;
import com.olp.entity.ExamAttemptAnswer;
import com.olp.entity.User;
import com.olp.exception.InvalidCredentialsException;
import com.olp.repository.ExamAttemptAnswerRepository;
import com.olp.repository.ExamQuestionRepository;
import com.olp.repository.QuizAttemptAnswerRepository;
import com.olp.repository.StudentPerformanceReadRepository;
import com.olp.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class StudentPerformanceServiceBranchCoverageTest {

    @Mock private StudentPerformanceReadRepository read;
    @Mock private UserRepository users;
    @Mock private CourseProgressService progress;
    @Mock private QuizAttemptAnswerRepository quizAnswers;
    @Mock private ExamAttemptAnswerRepository examAnswers;
    @Mock private ExamQuestionRepository examQuestions;

    private StudentPerformanceService service;
    private User student;
    private Course c1;
    private Course c2;

    @BeforeEach
    void setUp() {
        service = new StudentPerformanceService(read, users, progress, quizAnswers, examAnswers, examQuestions);
        student = new User("Stu", "stu@olp.com", "pw", "student");
        student.setId(1);
        c1 = new Course();
        c1.setId(10);
        c1.setTitle("C1");
        c2 = new Course();
        c2.setId(20);
        c2.setTitle("C2");
        when(read.existsByStudentIdAndCourseId(1, 10)).thenReturn(true);
    }

    @Test
    void resolveStudentAndRequireStudent_allBranches() {
        assertThrows(InvalidCredentialsException.class, () -> service.resolveStudent(null));
        var unauth = new TestingAuthenticationToken("stu@olp.com", "pw");
        unauth.setAuthenticated(false);
        assertThrows(InvalidCredentialsException.class, () -> service.resolveStudent(unauth));
        var nullPrincipal = new TestingAuthenticationToken(null, null);
        nullPrincipal.setAuthenticated(true);
        assertThrows(InvalidCredentialsException.class, () -> service.resolveStudent(nullPrincipal));

        User noId = new User("NoId", "n@olp.com", "pw", "student");
        var authNoId = new UsernamePasswordAuthenticationToken(noId, null, List.of());
        assertThrows(AccessDeniedException.class, () -> service.resolveStudent(authNoId));

        assertThrows(AccessDeniedException.class, () -> service.history(null, null));
        assertThrows(AccessDeniedException.class, () -> service.history(noId, null));
        User inst = new User("Inst", "i@olp.com", "pw", "instructor");
        inst.setId(2);
        assertThrows(AccessDeniedException.class, () -> service.history(inst, null));
    }

    @Test
    void historyTopicsTrendAndVisibility_allBranches() {
        // Assignment belonging to c2 vs c1, plus invalid/invisible ones
        Assignment a2 = new Assignment();
        a2.setId(1);
        a2.setCourse(c2);
        a2.setTitle("A2");
        a2.setMaxMarks(BigDecimal.TEN);
        a2.setResultsPublished(true);
        a2.setResultsWithheld(false);
        AssignmentSubmission subOtherCourse = new AssignmentSubmission();
        subOtherCourse.setId(1);
        subOtherCourse.setAssignment(a2);
        subOtherCourse.setAwardedMarks(BigDecimal.TEN);
        subOtherCourse.setSubmittedAt(LocalDateTime.now());
        subOtherCourse.setIsPublished(true);

        Assignment aNullMarks = new Assignment();
        aNullMarks.setId(2);
        aNullMarks.setCourse(c1);
        aNullMarks.setTitle("A0");
        aNullMarks.setMaxMarks(BigDecimal.ZERO); // percent == null -> trend skips null percentage
        aNullMarks.setResultsPublished(true);
        aNullMarks.setResultsWithheld(false);
        AssignmentSubmission subZeroMax = new AssignmentSubmission();
        subZeroMax.setId(2);
        subZeroMax.setAssignment(aNullMarks);
        subZeroMax.setAwardedMarks(BigDecimal.ONE);
        subZeroMax.setSubmittedAt(LocalDateTime.now());
        subZeroMax.setIsPublished(true);

        AssignmentSubmission subNull = new AssignmentSubmission();
        AssignmentSubmission subNoAssign = new AssignmentSubmission();
        Assignment aNoCourse = new Assignment();
        AssignmentSubmission subNoCourse = new AssignmentSubmission();
        subNoCourse.setAssignment(aNoCourse);
        AssignmentSubmission subNoMarks = new AssignmentSubmission();
        subNoMarks.setAssignment(a2);
        AssignmentSubmission subNoSubAt = new AssignmentSubmission();
        subNoSubAt.setAssignment(a2);
        subNoSubAt.setAwardedMarks(BigDecimal.ONE);
        AssignmentSubmission subUnpub = new AssignmentSubmission();
        subUnpub.setAssignment(a2);
        subUnpub.setAwardedMarks(BigDecimal.ONE);
        subUnpub.setSubmittedAt(LocalDateTime.now());
        subUnpub.setIsPublished(false);
        Assignment aWithheld = new Assignment();
        aWithheld.setCourse(c1);
        aWithheld.setResultsPublished(true);
        aWithheld.setResultsWithheld(true);
        AssignmentSubmission subWithheld = new AssignmentSubmission();
        subWithheld.setAssignment(aWithheld);
        subWithheld.setAwardedMarks(BigDecimal.ONE);
        subWithheld.setSubmittedAt(LocalDateTime.now());
        subWithheld.setIsPublished(true);

        when(read.assignments(1)).thenReturn(List.of(
                subOtherCourse, subZeroMax, subNoAssign, subNoCourse, subNoMarks, subNoSubAt, subUnpub, subWithheld));

        // QuizAttempts: invisible + other course + valid c1
        Quiz q1 = new Quiz();
        q1.setId(10);
        q1.setCourse(c1);
        q1.setTitle("Q1");
        q1.setTotalMarks(BigDecimal.TEN);
        q1.setResultsPublished(true);
        q1.setResultsWithheld(false);
        QuizAttempt qaValid = new QuizAttempt();
        qaValid.setId(100);
        qaValid.setQuiz(q1);
        qaValid.setObtainedMarks(BigDecimal.valueOf(8));
        qaValid.setSubmittedAt(LocalDateTime.now());
        qaValid.setIsPublished(true);

        Quiz q2 = new Quiz();
        q2.setId(11);
        q2.setCourse(c2);
        q2.setResultsPublished(true);
        q2.setResultsWithheld(false);
        QuizAttempt qaOther = new QuizAttempt();
        qaOther.setId(101);
        qaOther.setQuiz(q2);
        qaOther.setObtainedMarks(BigDecimal.ONE);
        qaOther.setSubmittedAt(LocalDateTime.now());
        qaOther.setIsPublished(true);

        QuizAttempt qaNoQuiz = new QuizAttempt();
        Quiz qNoCourse = new Quiz();
        QuizAttempt qaNoCourse = new QuizAttempt();
        qaNoCourse.setQuiz(qNoCourse);
        QuizAttempt qaNoMarks = new QuizAttempt();
        qaNoMarks.setQuiz(q1);
        QuizAttempt qaNoSub = new QuizAttempt();
        qaNoSub.setQuiz(q1);
        qaNoSub.setObtainedMarks(BigDecimal.ONE);
        QuizAttempt qaUnpub = new QuizAttempt();
        qaUnpub.setQuiz(q1);
        qaUnpub.setObtainedMarks(BigDecimal.ONE);
        qaUnpub.setSubmittedAt(LocalDateTime.now());
        qaUnpub.setIsPublished(false);

        when(read.quizzes(1)).thenReturn(List.of(qaValid, qaOther, qaNoQuiz, qaNoCourse, qaNoMarks, qaNoSub, qaUnpub));

        // ExamAttempts: invisible + other course + valid c1
        Exam e1 = new Exam();
        e1.setId(20);
        e1.setCourse(c1);
        e1.setTitle("E1");
        e1.setMaxMarks(BigDecimal.TEN);
        e1.setResultsPublished(true);
        e1.setResultsWithheld(false);
        ExamAttempt eaValid = new ExamAttempt();
        eaValid.setId(200);
        eaValid.setExam(e1);
        eaValid.setObtainedMarks(BigDecimal.valueOf(4));
        eaValid.setSubmittedAt(LocalDateTime.now());
        eaValid.setIsPublished(true);

        Exam e2 = new Exam();
        e2.setId(21);
        e2.setCourse(c2);
        e2.setResultsPublished(true);
        e2.setResultsWithheld(false);
        ExamAttempt eaOther = new ExamAttempt();
        eaOther.setId(201);
        eaOther.setExam(e2);
        eaOther.setObtainedMarks(BigDecimal.ONE);
        eaOther.setSubmittedAt(LocalDateTime.now());
        eaOther.setIsPublished(true);

        ExamAttempt eaNoExam = new ExamAttempt();
        Exam eNoCourse = new Exam();
        ExamAttempt eaNoCourse = new ExamAttempt();
        eaNoCourse.setExam(eNoCourse);
        ExamAttempt eaNoMarks = new ExamAttempt();
        eaNoMarks.setExam(e1);
        ExamAttempt eaNoSub = new ExamAttempt();
        eaNoSub.setExam(e1);
        eaNoSub.setObtainedMarks(BigDecimal.ONE);
        ExamAttempt eaUnpub = new ExamAttempt();
        eaUnpub.setExam(e1);
        eaUnpub.setObtainedMarks(BigDecimal.ONE);
        eaUnpub.setSubmittedAt(LocalDateTime.now());
        eaUnpub.setIsPublished(false);

        when(read.exams(1)).thenReturn(List.of(eaValid, eaOther, eaNoExam, eaNoCourse, eaNoMarks, eaNoSub, eaUnpub));

        // Answers for topics() with null question & null marks
        Question topicHigh = new Question();
        topicHigh.setId(1);
        topicHigh.setTopic("Arrays");
        topicHigh.setDefaultMarks(BigDecimal.TEN);
        Question topicLow = new Question();
        topicLow.setId(2);
        topicLow.setTopic("Graphs");
        topicLow.setDefaultMarks(BigDecimal.TEN);

        QuizAttemptAnswer qaaNullQ = new QuizAttemptAnswer();
        QuizAttemptAnswer qaaNullMarks = new QuizAttemptAnswer();
        qaaNullMarks.setQuestion(topicHigh);
        QuizAttemptAnswer qaaValid = new QuizAttemptAnswer();
        qaaValid.setQuestion(topicHigh);
        qaaValid.setAwardedMarks(BigDecimal.valueOf(8));
        qaaValid.setMaxMarks(BigDecimal.TEN);
        when(quizAnswers.findByAttemptId(100)).thenReturn(List.of(qaaNullQ, qaaNullMarks, qaaValid));

        ExamAttemptAnswer eaaNullQ = new ExamAttemptAnswer();
        ExamAttemptAnswer eaaNullMarks = new ExamAttemptAnswer(eaValid, topicLow, "ans", LocalDateTime.now());
        ExamAttemptAnswer eaaValid = new ExamAttemptAnswer(eaValid, topicLow, "ans", LocalDateTime.now());
        eaaValid.setMarksAwarded(BigDecimal.valueOf(2));
        when(examAnswers.findAnswers(200)).thenReturn(List.of(eaaNullQ, eaaNullMarks, eaaValid));
        when(examQuestions.findByExamIdAndQuestionId(20, 2)).thenReturn(Optional.empty());

        assertEquals(3, service.history(student, 10).size());
        assertEquals(2, service.topics(student, 10).size());
        assertEquals(1, service.practiceTopics(student, 10).size());
        assertEquals(2, service.trend(student, 10).size());

        Enrollment enrNullCourse = new Enrollment();
        Enrollment enrValid = new Enrollment();
        enrValid.setCourse(c1);
        when(read.enrollments(1)).thenReturn(List.of(enrNullCourse, enrValid));
        when(progress.getCourseProgress(1, 10)).thenReturn(new CourseProgressResponse(10, 1, 2, 50.0, List.of()));
        assertEquals(1, service.overview(student).courses().size());
    }
}
