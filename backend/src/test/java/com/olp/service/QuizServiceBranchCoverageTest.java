package com.olp.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.Clock;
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

import com.olp.dto.QuizQuestionRequest;
import com.olp.dto.QuizRequest;
import com.olp.dto.QuizResponse;
import com.olp.entity.Course;
import com.olp.entity.CourseModule;
import com.olp.entity.CourseSection;
import com.olp.entity.Lesson;
import com.olp.entity.LessonType;
import com.olp.entity.Question;
import com.olp.entity.QuestionType;
import com.olp.entity.Quiz;
import com.olp.entity.QuizQuestion;
import com.olp.entity.QuizStatus;
import com.olp.entity.User;
import com.olp.repository.CourseInstructorRepository;
import com.olp.repository.CourseModuleRepository;
import com.olp.repository.CourseRepository;
import com.olp.repository.LessonRepository;
import com.olp.repository.QuestionRepository;
import com.olp.repository.QuizQuestionRepository;
import com.olp.repository.QuizRepository;
import com.olp.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class QuizServiceBranchCoverageTest {

    @Mock private QuizRepository quizRepository;
    @Mock private QuestionRepository questionRepository;
    @Mock private QuizQuestionRepository quizQuestionRepository;
    @Mock private CourseRepository courseRepository;
    @Mock private CourseModuleRepository courseModuleRepository;
    @Mock private LessonRepository lessonRepository;
    @Mock private CourseInstructorRepository courseInstructorRepository;
    @Mock private UserRepository userRepository;

    private QuizService service;
    private User instructor;
    private User admin;
    private Course course;

    @BeforeEach
    void setUp() {
        service = new QuizService(
                quizRepository, questionRepository, quizQuestionRepository, courseRepository,
                courseModuleRepository, lessonRepository, courseInstructorRepository, userRepository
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
        when(quizRepository.save(any(Quiz.class))).thenAnswer(inv -> {
            Quiz q = inv.getArgument(0);
            if (q.getId() == null) q.setId(500);
            return q;
        });
        when(questionRepository.save(any(Question.class))).thenAnswer(inv -> {
            Question q = inv.getArgument(0);
            if (q.getId() == null) q.setId(600);
            return q;
        });
        when(quizQuestionRepository.save(any(QuizQuestion.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void createQuiz_andClockAndGetQuizzesByCourse_branches() {
        service.setClock(null);
        service.setClock(Clock.systemUTC());

        // Blank status, non-null maxAttempts, numericTolerance, showCorrectAnswers, showFeedback, answerReleaseTiming, empty questions
        QuizRequest req1 = new QuizRequest();
        req1.setCourseId(100);
        req1.setTitle("Q1");
        req1.setStatus("   ");
        req1.setMaxAttempts(3);
        req1.setNumericTolerance(BigDecimal.ONE);
        req1.setIsExam(false);
        req1.setShowCorrectAnswers(false);
        req1.setShowFeedback(false);
        req1.setAnswerReleaseTiming("AFTER_DEADLINE");
        req1.setQuestions(Collections.emptyList());
        QuizResponse r1 = service.createQuiz(instructor, req1);
        assertEquals("DRAFT", r1.getStatus());

        // PUBLISHED with empty questions and totalMarks == null vs totalMarks == ZERO vs totalMarks == 10
        QuizRequest pubNoMarks = new QuizRequest();
        pubNoMarks.setCourseId(100);
        pubNoMarks.setTitle("Q2");
        pubNoMarks.setStatus("PUBLISHED");
        pubNoMarks.setTotalMarks(null);
        assertNotNull(service.createQuiz(instructor, pubNoMarks));

        pubNoMarks.setTotalMarks(BigDecimal.ZERO);
        assertNotNull(service.createQuiz(instructor, pubNoMarks));

        pubNoMarks.setTotalMarks(BigDecimal.TEN);
        assertThrows(IllegalArgumentException.class, () -> service.createQuiz(instructor, pubNoMarks));

        // Questions non-empty with matching totalMarks vs mismatching totalMarks, plus blank questionType
        QuizQuestionRequest qqReq = new QuizQuestionRequest();
        qqReq.setQuestionText("2+2?");
        qqReq.setQuestionType("   ");
        qqReq.setMarks(BigDecimal.valueOf(5));
        QuizRequest withQ = new QuizRequest();
        withQ.setCourseId(100);
        withQ.setTitle("Q3");
        withQ.setTotalMarks(BigDecimal.valueOf(5));
        withQ.setQuestions(List.of(qqReq));
        assertNotNull(service.createQuiz(instructor, withQ));

        withQ.setTotalMarks(BigDecimal.valueOf(99));
        assertThrows(IllegalArgumentException.class, () -> service.createQuiz(instructor, withQ));

        // getQuizzesByCourse with non-blank statusFilter
        when(quizRepository.findByCourseIdAndStatusOrderByCreatedAtDesc(100, QuizStatus.DRAFT)).thenReturn(Collections.emptyList());
        assertTrue(service.getQuizzesByCourse(instructor, 100, "DRAFT").isEmpty());
    }

    @Test
    void updateQuiz_hierarchyAndQuestionLinkBranches() {
        CourseModule mod1 = new CourseModule(); mod1.setId(1); mod1.setCourse(course);
        CourseModule mod2 = new CourseModule(); mod2.setId(2); mod2.setCourse(course);
        CourseSection sec2 = new CourseSection(); sec2.setModule(mod2);
        Lesson lesson = new Lesson(); lesson.setId(50); lesson.setLessonType(LessonType.QUIZ); lesson.setSection(sec2);

        Quiz quiz = new Quiz(course, mod1, lesson, instructor, "Old", null, null, QuizStatus.DRAFT);
        quiz.setId(700);
        when(quizRepository.findById(700)).thenReturn(Optional.of(quiz));
        when(quizRepository.findByIdWithDetails(700)).thenReturn(Optional.of(quiz));
        when(courseModuleRepository.findByIdAndCourseId(1, 100)).thenReturn(Optional.of(mod1));
        when(lessonRepository.findById(50)).thenReturn(Optional.of(lesson));
        when(quizQuestionRepository.findByQuizIdOrderByOrderIndexAsc(700)).thenReturn(Collections.emptyList());

        // Matching courseId, moduleId != null with existing lesson in DIFFERENT module -> throws
        QuizRequest upReq = new QuizRequest();
        upReq.setCourseId(100);
        upReq.setModuleId(1);
        upReq.setTitle("New");
        upReq.setStatus("   ");
        assertThrows(IllegalArgumentException.class, () -> service.updateQuiz(instructor, 700, upReq));

        // createQuiz resolving courseId from lessonId alone
        QuizRequest byLesson = new QuizRequest();
        byLesson.setLessonId(50);
        byLesson.setTitle("By Lesson");
        assertNotNull(service.createQuiz(instructor, byLesson));

        // PUBLISHED update with numberOfQuestions > questions.size()
        quiz.setLesson(null);
        quiz.setTotalMarks(BigDecimal.valueOf(5));
        Question q = new Question(); q.setId(1); q.setQuestionText("Q1"); q.setQuestionType(QuestionType.MULTIPLE_CHOICE);
        QuizQuestion linked = new QuizQuestion(); linked.setMarks(BigDecimal.valueOf(5)); linked.setQuiz(quiz); linked.setQuestion(q);
        when(quizQuestionRepository.findByQuizIdOrderByOrderIndexAsc(700)).thenReturn(List.of(linked));
        upReq.setStatus("PUBLISHED");
        upReq.setNumberOfQuestions(5);
        assertThrows(IllegalArgumentException.class, () -> service.updateQuiz(instructor, 700, upReq));

        // numberOfQuestions <= questions.size() succeeds
        upReq.setNumberOfQuestions(1);
        assertNotNull(service.updateQuiz(instructor, 700, upReq));

        // attachSingleQuestion: sourceQuestion from other course with null createdBy, coInstructor=false vs true, admin=true
        Course otherCourse = new Course(); otherCourse.setId(999);
        Question foreignQ = new Question();
        foreignQ.setId(800);
        foreignQ.setCourse(otherCourse);
        foreignQ.setCreatedBy(null);
        foreignQ.setIsBankQuestion(false);
        when(questionRepository.findById(800)).thenReturn(Optional.of(foreignQ));

        QuizQuestionRequest linkForeign = new QuizQuestionRequest();
        linkForeign.setQuestionId(800);
        QuizRequest linkReq = new QuizRequest();
        linkReq.setCourseId(100);
        linkReq.setTitle("Link");
        linkReq.setQuestions(List.of(linkForeign));
        when(courseInstructorRepository.existsByCourseIdAndInstructorId(999, 10)).thenReturn(false);
        assertThrows(AccessDeniedException.class, () -> service.createQuiz(instructor, linkReq));

        when(courseInstructorRepository.existsByCourseIdAndInstructorId(999, 10)).thenReturn(true);
        assertNotNull(service.createQuiz(instructor, linkReq));

        // Admin can link any question
        foreignQ.setCourse(null);
        assertNotNull(service.createQuiz(admin, linkReq));

        // Blank questionText when questionId is null
        QuizQuestionRequest blankTextQ = new QuizQuestionRequest();
        blankTextQ.setQuestionText("   ");
        linkReq.setQuestions(List.of(blankTextQ));
        assertThrows(IllegalArgumentException.class, () -> service.createQuiz(instructor, linkReq));
    }
}
