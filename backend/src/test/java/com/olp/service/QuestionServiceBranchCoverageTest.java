package com.olp.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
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

import com.olp.dto.GradingPolicy;
import com.olp.dto.QuestionBankFilterRequest;
import com.olp.dto.QuestionEvaluationRequest;
import com.olp.dto.QuestionRequest;
import com.olp.entity.Course;
import com.olp.entity.Question;
import com.olp.entity.QuestionType;
import com.olp.entity.User;
import com.olp.repository.CourseInstructorRepository;
import com.olp.repository.CourseRepository;
import com.olp.repository.QuestionRepository;
import com.olp.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class QuestionServiceBranchCoverageTest {

    @Mock private QuestionRepository questionRepository;
    @Mock private CourseRepository courseRepository;
    @Mock private CourseInstructorRepository courseInstructorRepository;
    @Mock private UserRepository userRepository;
    @Mock private AutoGradingService autoGradingService;

    private QuestionService service;
    private User instructor;
    private User otherInstructor;
    private Course course;

    @BeforeEach
    void setUp() {
        service = new QuestionService(
                questionRepository, courseRepository, courseInstructorRepository,
                userRepository, autoGradingService);
        instructor = new User("Inst", "inst@olp.com", "pw", "instructor");
        instructor.setId(1);
        instructor.setAccountStatus("active");
        otherInstructor = new User("Other", "other@olp.com", "pw", "instructor");
        otherInstructor.setId(2);
        otherInstructor.setAccountStatus("active");

        course = new Course();
        course.setId(10);
        course.setTitle("Java");
        course.setInstructor(instructor);

        when(courseRepository.findById(10)).thenReturn(Optional.of(course));
        when(questionRepository.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void evaluateDescriptiveAndParsingBranches() {
        Question q = new Question();
        q.setId(50);
        q.setCourse(null);
        q.setCreatedBy(instructor);
        q.setQuestionType(QuestionType.MULTIPLE_SELECT);
        q.setOptionsJson("[\"A\",\"B\"]");
        q.setCorrectAnswer("[\"A\"]");
        q.setDefaultMarks(BigDecimal.TEN);
        when(questionRepository.findById(50)).thenReturn(Optional.of(q));
        when(questionRepository.findByIdWithDetails(50)).thenReturn(Optional.of(q));

        // requiresManualGrading(null)
        assertFalse(service.requiresManualGrading(null));

        // evaluateQuestion: null request, blank answer + selectedOptions, explicit policy
        QuestionEvaluationRequest evalReq = new QuestionEvaluationRequest();
        evalReq.setSubmittedAnswer("   ");
        evalReq.setSelectedOptions(List.of("A"));
        evalReq.setPolicy(new GradingPolicy());
        service.evaluateQuestion(instructor, 50, evalReq);
        service.evaluateQuestion(instructor, 50, null);
        verify(autoGradingService, times(2)).evaluateQuestion(eq(q), any(), any());

        // findAndVerifyQuestionAccess: course == null & createdBy == null / different user
        assertThrows(AccessDeniedException.class, () -> service.evaluateQuestion(otherInstructor, 50, null));
        q.setCreatedBy(null);
        assertThrows(AccessDeniedException.class, () -> service.evaluateQuestion(instructor, 50, null));

        // validateDescriptive: null / <= 0 defaultMarks, null rubric
        QuestionRequest descReq = new QuestionRequest();
        descReq.setQuestionText("Explain OOP");
        descReq.setQuestionType("DESCRIPTIVE");
        descReq.setDefaultMarks(null);
        assertThrows(IllegalArgumentException.class, () -> service.createQuestion(instructor, descReq));
        descReq.setDefaultMarks(BigDecimal.ZERO);
        assertThrows(IllegalArgumentException.class, () -> service.createQuestion(instructor, descReq));
        descReq.setDefaultMarks(BigDecimal.TEN);
        descReq.setGradingRubric("   ");
        assertThrows(IllegalArgumentException.class, () -> service.createQuestion(instructor, descReq));

        // resolveOptions & resolveAnswersList branches via MULTIPLE_SELECT
        QuestionRequest msReq = new QuestionRequest();
        msReq.setQuestionText("Select");
        msReq.setQuestionType("MULTIPLE_SELECT");
        msReq.setOptions(List.of("A", " ")); // blank option
        msReq.setCorrectAnswers(List.of("A"));
        assertThrows(IllegalArgumentException.class, () -> service.createQuestion(instructor, msReq));

        msReq.setOptions(List.of("A", "a")); // duplicate option
        assertThrows(IllegalArgumentException.class, () -> service.createQuestion(instructor, msReq));

        msReq.setOptions(null);
        msReq.setOptionsJson("[\"A\",\"B\"]");
        msReq.setCorrectAnswers(null);
        msReq.setCorrectAnswer("A,B"); // comma-separated
        assertNotNull(service.createQuestion(instructor, msReq));

        // mapToQuestionResponse with null questionType & non-json options
        Question qNullType = new Question();
        qNullType.setId(51);
        qNullType.setQuestionType(null);
        qNullType.setOptionsJson("plain");
        assertNull(service.mapToQuestionResponse(qNullType).getQuestionType());
    }

    @Test
    void filterBankTagsSearchAndCopyBranches() {
        Question q1 = new Question();
        q1.setId(60);
        q1.setQuestionType(QuestionType.MULTIPLE_CHOICE);
        q1.setIsBankQuestion(true);
        q1.setOrigin(null);
        q1.setTags(null);
        q1.setTopic(null);
        q1.setQuestionText("Text");
        q1.setExplanation(null);

        Question q2 = new Question();
        q2.setId(61);
        q2.setQuestionType(QuestionType.TRUE_FALSE);
        q2.setIsBankQuestion(true);
        q2.setOrigin("MANUAL");
        q2.setTags("java-core, spring");
        q2.setTopic("OOP");
        q2.setQuestionText("Other");
        q2.setExplanation("Polymorphism");

        when(questionRepository.findAccessibleByInstructorId(1)).thenReturn(List.of(q1, q2));

        QuestionBankFilterRequest filter = new QuestionBankFilterRequest();
        filter.setIsLatest(false);
        filter.setOrigin("manual");
        filter.setTag("spring");
        filter.setSearch("polymorphism");
        assertNotNull(service.searchQuestionBank(instructor, filter));

        // Partial tag match via contains
        filter.setOrigin(null);
        filter.setTag("core");
        filter.setSearch(null);
        assertNotNull(service.searchQuestionBank(instructor, filter));

        // copyQuestion with targetCourseId == null
        q1.setCourse(course);
        when(questionRepository.findById(60)).thenReturn(Optional.of(q1));
        when(questionRepository.findByIdWithDetails(60)).thenReturn(Optional.of(q1));
        assertNotNull(service.copyQuestion(instructor, 60, null));
    }
}
