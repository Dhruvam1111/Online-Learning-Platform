package com.olp.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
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
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

import com.olp.dto.ExamCreateRequest;
import com.olp.dto.ExamUpdateRequest;
import com.olp.dto.QuestionCorrectionPolicyRequest;
import com.olp.entity.Course;
import com.olp.entity.CoursePrerequisite;
import com.olp.entity.Exam;
import com.olp.entity.ExamAttempt;
import com.olp.entity.ExamQuestion;
import com.olp.entity.Question;
import com.olp.entity.User;
import com.olp.exception.InvalidCredentialsException;
import com.olp.repository.CourseInstructorRepository;
import com.olp.repository.CoursePrerequisiteRepository;
import com.olp.repository.CourseRepository;
import com.olp.repository.EnrollmentRepository;
import com.olp.repository.ExamAttemptRepository;
import com.olp.repository.ExamBlueprintRepository;
import com.olp.repository.ExamQuestionRepository;
import com.olp.repository.ExamRepository;
import com.olp.repository.QuestionRepository;
import com.olp.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ExamServiceBranchCoverageTest {

    @Mock private ExamRepository examRepository;
    @Mock private ExamQuestionRepository examQuestionRepository;
    @Mock private ExamAttemptRepository examAttemptRepository;
    @Mock private CourseRepository courseRepository;
    @Mock private CourseInstructorRepository courseInstructorRepository;
    @Mock private EnrollmentRepository enrollmentRepository;
    @Mock private CoursePrerequisiteRepository coursePrerequisiteRepository;
    @Mock private CourseProgressService courseProgressService;
    @Mock private QuestionRepository questionRepository;
    @Mock private UserRepository userRepository;
    @Mock private ApplicationEventPublisher eventPublisher;
    @Mock private ExamBlueprintRepository examBlueprintRepository;
    @Mock private ExamRandomizationService examRandomizationService;

    private ExamService fullService;
    private ExamService bareService;

    private User instructor;
    private User admin;
    private User student;
    private Course course;

    @BeforeEach
    void setUp() {
        fullService = new ExamService(
                examRepository, examQuestionRepository, examAttemptRepository, courseRepository,
                courseInstructorRepository, enrollmentRepository, coursePrerequisiteRepository,
                courseProgressService, questionRepository, userRepository, eventPublisher,
                examBlueprintRepository, examRandomizationService
        );
        bareService = new ExamService(
                examRepository, examQuestionRepository, examAttemptRepository, courseRepository,
                null, enrollmentRepository, null, null,
                questionRepository, userRepository, null, null, null
        );

        instructor = new User(); instructor.setId(10); instructor.setRole("INSTRUCTOR");
        admin = new User(); admin.setId(1); admin.setRole("ADMIN");
        student = new User(); student.setId(20); student.setRole("STUDENT");

        course = new Course();
        course.setId(100);
        course.setTitle("Java");
        course.setInstructor(instructor);
        when(courseRepository.findById(100)).thenReturn(Optional.of(course));
        when(examRepository.save(any(Exam.class))).thenAnswer(inv -> {
            Exam e = inv.getArgument(0);
            if (e.getId() == null) e.setId(500);
            return e;
        });
        when(examQuestionRepository.save(any(ExamQuestion.class))).thenAnswer(inv -> inv.getArgument(0));
        when(examAttemptRepository.save(any(ExamAttempt.class))).thenAnswer(inv -> {
            ExamAttempt a = inv.getArgument(0);
            if (a.getId() == null) a.setId(900);
            return a;
        });
    }

    @Test
    void resolveUser_clock_andCreateExamBranches() {
        fullService.setClock(null);
        fullService.setClock(Clock.systemUTC());

        assertThrows(InvalidCredentialsException.class, () -> fullService.resolveUser(null));
        Authentication authNull = mock(Authentication.class);
        when(authNull.getPrincipal()).thenReturn(null);
        assertThrows(InvalidCredentialsException.class, () -> fullService.resolveUser(authNull));

        ExamCreateRequest blankTitle = new ExamCreateRequest();
        blankTitle.setCourseId(100);
        blankTitle.setTitle("   ");
        assertThrows(IllegalArgumentException.class, () -> fullService.createExam(instructor, blankTitle));

        ExamCreateRequest req = new ExamCreateRequest();
        req.setCourseId(100);
        req.setTitle("Midterm");
        req.setDescription("   ");
        req.setStartWindow(LocalDateTime.now().minusHours(1));
        req.setEndWindow(LocalDateTime.now().plusHours(2));
        req.setDurationMinutes(60);
        req.setMaxMarks(BigDecimal.valueOf(100));
        req.setIsRandomized(true);
        req.setTotalSets(0);
        req.setBlueprints(Collections.emptyList());
        req.setQuestionIds(Collections.emptyList());
        assertNotNull(bareService.createExam(instructor, req));

        // totalSets == null and non-empty questionIds with null defaultMarks
        req.setTotalSets(null);
        Question q = new Question();
        q.setId(1);
        q.setDefaultMarks(null);
        q.setQuestionType(null);
        when(questionRepository.findById(1)).thenReturn(Optional.of(q));
        req.setQuestionIds(List.of(1));
        assertNotNull(fullService.createExam(instructor, req));

        // updateExam with blank title & null description
        Exam existing = new Exam();
        existing.setId(500);
        existing.setCourse(course);
        existing.setTitle("Old");
        existing.setStartWindow(req.getStartWindow());
        existing.setEndWindow(req.getEndWindow());
        existing.setDurationMinutes(60);
        existing.setMaxMarks(BigDecimal.valueOf(100));
        existing.setPassingMarks(BigDecimal.valueOf(40));
        existing.setMaxAttempts(2);
        existing.setRequireEnrollment(true);
        existing.setStatus("SCHEDULED");
        when(examRepository.findById(500)).thenReturn(Optional.of(existing));
        ExamUpdateRequest up = new ExamUpdateRequest();
        up.setTitle("   ");
        up.setDescription(null);
        assertNotNull(fullService.updateExam(instructor, 500, up));
    }

    @Test
    void access_linkQuestions_startExam_andPolicyBranches() {
        Exam exam = new Exam();
        exam.setId(600);
        exam.setCourse(course);
        exam.setTitle("Final");
        exam.setStartWindow(LocalDateTime.now(ZoneOffset.UTC).minusHours(1));
        exam.setEndWindow(LocalDateTime.now(ZoneOffset.UTC).plusHours(2));
        exam.setDurationMinutes(60);
        exam.setMaxMarks(BigDecimal.valueOf(100));
        exam.setPassingMarks(BigDecimal.valueOf(40));
        exam.setMaxAttempts(2);
        exam.setRequireEnrollment(true);
        exam.setStatus("PUBLISHED");
        when(examRepository.findById(600)).thenReturn(Optional.of(exam));

        // getExam and getCorrectionPolicy with null user, admin, student (requireEnrollment false)
        exam.setRequireEnrollment(false);
        assertNotNull(fullService.getExam(null, 600));
        assertNotNull(fullService.getExam(admin, 600));
        assertNotNull(fullService.getExam(student, 600));
        assertNotNull(fullService.getCorrectionPolicy(null, 600));
        assertNotNull(fullService.getCorrectionPolicy(admin, 600));
        assertNotNull(fullService.getCorrectionPolicy(student, 600));
        assertNotNull(fullService.getCorrectionPolicy(instructor, 600));

        // getCourseExams with null user & student
        when(examRepository.findByCourseId(100)).thenReturn(List.of(exam));
        assertEquals(1, fullService.getCourseExams(null, 100).size());
        assertEquals(1, fullService.getCourseExams(student, 100).size());

        // linkQuestionsToExam with null list vs list with null defaultMarks/questionType
        assertTrue(fullService.linkQuestionsToExam(instructor, 600, null).isEmpty());
        Question q = new Question(); q.setId(1); q.setDefaultMarks(null); q.setQuestionType(null);
        when(questionRepository.findById(1)).thenReturn(Optional.of(q));
        assertEquals(1, fullService.linkQuestionsToExam(instructor, 600, List.of(1)).size());

        // startExam randomized with null seed, null totalSets, empty blueprints, empty permutation
        exam.setIsRandomized(true);
        exam.setRandomSeed(null);
        exam.setTotalSets(null);
        exam.setRequireEnrollment(true);
        when(enrollmentRepository.existsByStudentIdAndCourseId(20, 100)).thenReturn(true);
        ExamQuestion eq = new ExamQuestion(exam, q, 1, BigDecimal.ONE, 1);
        eq.setId(10);
        when(examBlueprintRepository.findByExamIdOrderByOrderIndexAsc(600)).thenReturn(Collections.emptyList());
        when(examQuestionRepository.findByExamIdOrderByOrderIndexAsc(600)).thenReturn(List.of(eq));
        when(examRandomizationService.shuffleOptions(any(), anyLong()))
                .thenReturn(new ExamRandomizationService.ShuffledOptionsResult(null, Collections.emptyList()));
        var attemptRes = fullService.startExam(student, 600);
        assertEquals("SET_A", attemptRes.getSetLabel());

        // bareService startExam (examRandomizationService == null)
        assertNotNull(bareService.startExam(student, 600));

        // verifyCourseAssociation with null course instructor and bareService (courseInstructorRepository == null)
        course.setInstructor(null);
        assertThrows(AccessDeniedException.class, () -> bareService.verifyCourseAssociation(100, instructor));
        when(courseInstructorRepository.existsByCourseIdAndInstructorId(100, 10)).thenReturn(false);
        assertThrows(AccessDeniedException.class, () -> fullService.verifyCourseAssociation(100, instructor));
        when(courseInstructorRepository.existsByCourseIdAndInstructorId(100, 10)).thenReturn(true);
        fullService.verifyCourseAssociation(100, instructor);

        // updateCorrectionPolicy null request & null policy
        assertThrows(IllegalArgumentException.class, () -> fullService.updateCorrectionPolicy(instructor, 600, null));
        QuestionCorrectionPolicyRequest emptyPol = new QuestionCorrectionPolicyRequest();
        assertThrows(IllegalArgumentException.class, () -> fullService.updateCorrectionPolicy(instructor, 600, emptyPol));

        // checkEligibility with requirePrerequisites=true & non-COURSE prerequisite
        exam.setRequirePrerequisites(true);
        CoursePrerequisite skillPrereq = new CoursePrerequisite();
        skillPrereq.setPrerequisiteType("SKILL");
        when(coursePrerequisiteRepository.findByCourseIdOrderByIdAsc(100)).thenReturn(List.of(skillPrereq));
        assertNotNull(fullService.checkEligibility(student, 600));
    }
}
