package com.olp.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

import com.olp.dto.AssessmentPerformanceSummaryDto;
import com.olp.dto.CourseAssessmentsOverviewResponse;
import com.olp.dto.PageResponse;
import com.olp.dto.StudentAssessmentPerformanceDto;
import com.olp.dto.StudentCoursePerformanceReport;
import com.olp.entity.Course;
import com.olp.entity.Enrollment;
import com.olp.entity.Exam;
import com.olp.entity.ExamAttempt;
import com.olp.entity.Quiz;
import com.olp.entity.QuizAttempt;
import com.olp.entity.QuizAttemptStatus;
import com.olp.entity.User;
import com.olp.exception.InvalidCredentialsException;
import com.olp.exception.ResourceNotFoundException;
import com.olp.repository.CourseInstructorRepository;
import com.olp.repository.CourseRepository;
import com.olp.repository.EnrollmentRepository;
import com.olp.repository.ExamAttemptRepository;
import com.olp.repository.ExamRepository;
import com.olp.repository.QuizAttemptRepository;
import com.olp.repository.QuizRepository;
import com.olp.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class InstructorPerformanceServiceBranchCoverageTest {

    @Mock private CourseRepository courseRepository;
    @Mock private CourseInstructorRepository courseInstructorRepository;
    @Mock private QuizRepository quizRepository;
    @Mock private QuizAttemptRepository quizAttemptRepository;
    @Mock private ExamRepository examRepository;
    @Mock private ExamAttemptRepository examAttemptRepository;
    @Mock private EnrollmentRepository enrollmentRepository;
    @Mock private UserRepository userRepository;

    @InjectMocks
    private InstructorPerformanceService service;

    private User instructor;
    private User student1;
    private User student2;
    private Course course;

    @BeforeEach
    void setUp() {
        instructor = new User();
        instructor.setId(1);
        instructor.setName("Prof");
        instructor.setEmail("prof@olp.com");
        instructor.setRole("INSTRUCTOR");

        student1 = new User();
        student1.setId(10);
        student1.setName("Alice");
        student1.setEmail("alice@olp.com");

        student2 = new User();
        student2.setId(11);
        student2.setName(null);
        student2.setEmail(null);

        course = new Course();
        course.setId(100);
        course.setTitle("Java 101");
        course.setInstructor(instructor);
    }

    @Test
    void resolveUser_branches() {
        assertThrows(InvalidCredentialsException.class, () -> service.resolveUser(null));

        Authentication authNullPrincipal = mock(Authentication.class);
        when(authNullPrincipal.getPrincipal()).thenReturn(null);
        assertThrows(InvalidCredentialsException.class, () -> service.resolveUser(authNullPrincipal));

        Authentication authUser = mock(Authentication.class);
        when(authUser.getPrincipal()).thenReturn(instructor);
        assertSame(instructor, service.resolveUser(authUser));

        Authentication authEmail = mock(Authentication.class);
        when(authEmail.getPrincipal()).thenReturn("alice@olp.com");
        when(authEmail.getName()).thenReturn("alice@olp.com");
        when(userRepository.findByEmail("alice@olp.com")).thenReturn(Optional.of(student1));
        assertSame(student1, service.resolveUser(authEmail));

        Authentication authMissing = mock(Authentication.class);
        when(authMissing.getPrincipal()).thenReturn("missing@olp.com");
        when(authMissing.getName()).thenReturn("missing@olp.com");
        when(userRepository.findByEmail("missing@olp.com")).thenReturn(Optional.empty());
        assertThrows(InvalidCredentialsException.class, () -> service.resolveUser(authMissing));
    }

    @Test
    void verifyCourseAccess_coInstructorAndRoleAdminAndNullInstructor() {
        Course noInstCourse = new Course();
        noInstCourse.setId(101);
        noInstCourse.setInstructor(null);
        when(courseRepository.findById(101)).thenReturn(Optional.of(noInstCourse));
        when(courseInstructorRepository.existsByCourseIdAndInstructorId(101, 1)).thenReturn(true);
        when(quizRepository.findByCourseIdOrderByCreatedAtDesc(101)).thenReturn(Collections.emptyList());
        when(examRepository.findByCourseId(101)).thenReturn(Collections.emptyList());

        CourseAssessmentsOverviewResponse resp = service.getCourseAssessmentsOverview(101, instructor);
        assertNull(resp.getOverallAveragePassRate());

        User roleAdmin = new User();
        roleAdmin.setId(99);
        roleAdmin.setRole("ROLE_ADMIN");
        when(courseInstructorRepository.existsByCourseIdAndInstructorId(101, 99)).thenReturn(false);
        assertNotNull(service.getCourseAssessmentsOverview(101, roleAdmin));

        User plainStudent = new User();
        plainStudent.setId(55);
        plainStudent.setRole("STUDENT");
        when(courseInstructorRepository.existsByCourseIdAndInstructorId(101, 55)).thenReturn(false);
        assertThrows(AccessDeniedException.class, () -> service.getCourseAssessmentsOverview(101, plainStudent));
    }

    @Test
    void overviewAndSummary_nullMarks_nullCourse_andMultipleAttempts() {
        when(courseRepository.findById(100)).thenReturn(Optional.of(course));

        Quiz qNullMarks = new Quiz();
        qNullMarks.setId(1);
        qNullMarks.setTitle("Q1");
        qNullMarks.setCourse(null);
        qNullMarks.setTotalMarks(null);
        qNullMarks.setPassingMarks(null);

        QuizAttempt qaNull = new QuizAttempt();
        qaNull.setId(10);
        qaNull.setStudent(null);
        qaNull.setObtainedMarks(null);
        QuizAttempt qaNoStudentWithMarks = new QuizAttempt();
        qaNoStudentWithMarks.setId(1001);
        qaNoStudentWithMarks.setStudent(null);
        qaNoStudentWithMarks.setObtainedMarks(BigDecimal.TEN);
        when(quizAttemptRepository.findPublishedAttemptsByQuizId(1)).thenReturn(Arrays.asList(qaNull, qaNoStudentWithMarks));

        Quiz qEmptyOverview = new Quiz();
        qEmptyOverview.setId(99);
        qEmptyOverview.setTitle("QEmpty");
        qEmptyOverview.setCourse(course);
        when(quizAttemptRepository.findPublishedAttemptsByQuizId(99)).thenReturn(Collections.emptyList());

        Quiz qZeroMarks = new Quiz();
        qZeroMarks.setId(2);
        qZeroMarks.setTitle("Q2");
        qZeroMarks.setCourse(course);
        qZeroMarks.setTotalMarks(BigDecimal.ZERO);
        qZeroMarks.setPassingMarks(BigDecimal.valueOf(60));

        QuizAttempt qa1 = new QuizAttempt();
        qa1.setId(11);
        qa1.setStudent(student1);
        qa1.setObtainedMarks(BigDecimal.valueOf(80));
        QuizAttempt qa2 = new QuizAttempt();
        qa2.setId(12);
        qa2.setStudent(student1);
        qa2.setObtainedMarks(BigDecimal.valueOf(70)); // lower than currentBest
        QuizAttempt qa3 = new QuizAttempt();
        qa3.setId(13);
        qa3.setStudent(student1);
        qa3.setObtainedMarks(BigDecimal.valueOf(90)); // higher than currentBest
        when(quizAttemptRepository.findPublishedAttemptsByQuizId(2)).thenReturn(Arrays.asList(qa1, qa2, qa3));

        Exam eNullMarks = new Exam();
        eNullMarks.setId(3);
        eNullMarks.setTitle("E1");
        eNullMarks.setCourse(null);
        eNullMarks.setMaxMarks(null);
        eNullMarks.setPassingMarks(null);

        ExamAttempt eaNull = new ExamAttempt();
        eaNull.setId(20);
        eaNull.setStudent(null);
        eaNull.setObtainedMarks(null);
        when(examAttemptRepository.findPublishedAttemptsByExamId(3)).thenReturn(List.of(eaNull));

        Exam eZeroMarks = new Exam();
        eZeroMarks.setId(4);
        eZeroMarks.setTitle("E2");
        eZeroMarks.setCourse(course);
        eZeroMarks.setMaxMarks(BigDecimal.ZERO);
        eZeroMarks.setPassingMarks(BigDecimal.valueOf(50));
        when(examAttemptRepository.findPublishedAttemptsByExamId(4)).thenReturn(Collections.emptyList());

        when(quizRepository.findByCourseIdOrderByCreatedAtDesc(100)).thenReturn(Arrays.asList(qNullMarks, qZeroMarks, qEmptyOverview));
        when(examRepository.findByCourseId(100)).thenReturn(Arrays.asList(eNullMarks, eZeroMarks));

        CourseAssessmentsOverviewResponse overview = service.getCourseAssessmentsOverview(100, instructor);
        assertEquals(5, overview.getTotalAssessments());
        assertEquals(100.0, overview.getOverallAveragePassRate());

        // Quiz belongs to another course or null course
        when(quizRepository.findById(1)).thenReturn(Optional.of(qNullMarks));
        assertThrows(ResourceNotFoundException.class,
                () -> service.getAssessmentSummary(100, "QUIZ", 1, instructor));

        Course otherCourse = new Course();
        otherCourse.setId(999);
        qNullMarks.setCourse(otherCourse);
        assertThrows(ResourceNotFoundException.class,
                () -> service.getAssessmentSummary(100, "QUIZ", 1, instructor));
    }

    @Test
    void getStudentsPerformanceForAssessment_searchPaginationAndNullAttemptFields() {
        when(courseRepository.findById(100)).thenReturn(Optional.of(course));

        Quiz quiz = new Quiz();
        quiz.setId(5);
        quiz.setTitle("Q5");
        quiz.setCourse(course);
        quiz.setTotalMarks(null);
        quiz.setPassingMarks(null);
        when(quizRepository.findById(5)).thenReturn(Optional.of(quiz));

        QuizAttempt qa1 = new QuizAttempt();
        qa1.setId(101);
        qa1.setStudent(student1);
        qa1.setAttemptNumber(null);
        qa1.setObtainedMarks(null);
        qa1.setStatus(null);
        qa1.setPublished(false);
        qa1.setSubmittedAt(null);
        qa1.setUpdatedAt(LocalDateTime.now());

        QuizAttempt qa2 = new QuizAttempt();
        qa2.setId(102);
        qa2.setStudent(student2); // name null, email null
        qa2.setAttemptNumber(1);
        qa2.setObtainedMarks(BigDecimal.valueOf(40)); // < 50 passing
        qa2.setStatus(QuizAttemptStatus.SUBMITTED);
        qa2.setPublished(true);
        qa2.setSubmittedAt(LocalDateTime.now());

        User student3 = new User();
        student3.setId(12);
        student3.setName(null);
        student3.setEmail("bob@olp.com");
        QuizAttempt qa3 = new QuizAttempt();
        qa3.setId(103);
        qa3.setStudent(student3);
        qa3.setAttemptNumber(1);
        qa3.setObtainedMarks(BigDecimal.valueOf(75));

        QuizAttempt qaNoStudent = new QuizAttempt();
        qaNoStudent.setId(104);
        qaNoStudent.setStudent(null);

        when(quizAttemptRepository.findPublishedAttemptsByQuizId(5))
                .thenReturn(Arrays.asList(qa1, qa2, qa3, qaNoStudent));

        // Search by email when name is null, size <= 0 -> 10
        PageResponse<StudentAssessmentPerformanceDto> byEmail = service.getStudentsPerformanceForAssessment(
                100, "QUIZ", 5, "bob@", 0, 0, instructor);
        assertEquals(1, byEmail.getTotalElements());
        assertTrue(byEmail.isLast());

        // Search with blank string and size > 100 -> capped at 100, page 0 of 1 -> isLast true
        PageResponse<StudentAssessmentPerformanceDto> allBlank = service.getStudentsPerformanceForAssessment(
                100, "QUIZ", 5, "   ", 0, 500, instructor);
        assertEquals(3, allBlank.getTotalElements());
        assertEquals(100, allBlank.getPageSize());

        // Page 0 of size 1 -> isLast false
        PageResponse<StudentAssessmentPerformanceDto> firstOfThree = service.getStudentsPerformanceForAssessment(
                100, "QUIZ", 5, null, 0, 1, instructor);
        assertFalse(firstOfThree.isLast());
        assertEquals(3, firstOfThree.getTotalPages());

        // Search matching nothing -> totalPages 0, isLast true
        PageResponse<StudentAssessmentPerformanceDto> emptyPage = service.getStudentsPerformanceForAssessment(
                100, "QUIZ", 5, "zzz", 0, 10, instructor);
        assertEquals(0, emptyPage.getTotalElements());
        assertTrue(emptyPage.isLast());

        // Page beyond totalElements when totalPages > 0 -> isLast true
        PageResponse<StudentAssessmentPerformanceDto> beyondPage = service.getStudentsPerformanceForAssessment(
                100, "QUIZ", 5, null, 5, 1, instructor);
        assertTrue(beyondPage.isLast());
        assertTrue(beyondPage.getContent().isEmpty());

        // Zero totalMarks in quiz stats
        quiz.setTotalMarks(BigDecimal.ZERO);
        assertEquals(3, service.getStudentsPerformanceForAssessment(100, "QUIZ", 5, null, 0, 10, instructor).getTotalElements());

        // Quiz wrong course (null course and mismatched courseId) throws in getStudentsPerformanceForAssessment and getStudentAttemptsForAssessment
        Quiz otherQuiz = new Quiz();
        otherQuiz.setId(6);
        otherQuiz.setCourse(null);
        when(quizRepository.findById(6)).thenReturn(Optional.of(otherQuiz));
        assertThrows(ResourceNotFoundException.class,
                () -> service.getStudentsPerformanceForAssessment(100, "QUIZ", 6, null, 0, 10, instructor));
        when(userRepository.findById(10)).thenReturn(Optional.of(student1));
        assertThrows(ResourceNotFoundException.class,
                () -> service.getStudentAttemptsForAssessment(100, "QUIZ", 6, 10, instructor));

        Course otherCourse = new Course();
        otherCourse.setId(888);
        otherQuiz.setCourse(otherCourse);
        assertThrows(ResourceNotFoundException.class,
                () -> service.getStudentsPerformanceForAssessment(100, "QUIZ", 6, null, 0, 10, instructor));
        assertThrows(ResourceNotFoundException.class,
                () -> service.getStudentAttemptsForAssessment(100, "QUIZ", 6, 10, instructor));
    }

    @Test
    void examStatsAndStudentCourseReport_branches() {
        when(courseRepository.findById(100)).thenReturn(Optional.of(course));
        when(userRepository.findById(10)).thenReturn(Optional.of(student1));
        Enrollment enrollment = new Enrollment();
        enrollment.setEnrolledAt(LocalDateTime.now());
        when(enrollmentRepository.findByStudentIdAndCourseId(10, 100)).thenReturn(Optional.of(enrollment));

        Exam exam = new Exam();
        exam.setId(50);
        exam.setTitle("Final");
        exam.setCourse(course);
        exam.setMaxMarks(null);
        exam.setPassingMarks(null);
        when(examRepository.findByIdAndCourseId(50, 100)).thenReturn(Optional.of(exam));

        ExamAttempt eaNull = new ExamAttempt();
        eaNull.setId(501);
        eaNull.setStudent(student1);
        eaNull.setAttemptNumber(null);
        eaNull.setObtainedMarks(null);
        eaNull.setStatus(null);
        eaNull.setIsPublished(null);
        eaNull.setSubmittedAt(null);
        eaNull.setUpdatedAt(LocalDateTime.now());

        ExamAttempt eaNoStudent = new ExamAttempt();
        eaNoStudent.setId(502);
        eaNoStudent.setStudent(null);

        when(examAttemptRepository.findPublishedAttemptsByExamId(50))
                .thenReturn(Arrays.asList(eaNull, eaNoStudent));

        PageResponse<StudentAssessmentPerformanceDto> examPage = service.getStudentsPerformanceForAssessment(
                100, "EXAM", 50, null, 0, 10, instructor);
        assertEquals(1, examPage.getTotalElements());
        assertFalse(examPage.getContent().get(0).isPassed());
        assertNull(examPage.getContent().get(0).getBestPercentage());

        exam.setMaxMarks(BigDecimal.ZERO);
        assertEquals(1, service.getStudentsPerformanceForAssessment(100, "EXAM", 50, null, 0, 10, instructor).getTotalElements());
        exam.setMaxMarks(null);

        // Student course report: quiz with 0 attempts, quiz with null marks, exam with fail marks, exam with 0 attempts
        Quiz qEmpty = new Quiz();
        qEmpty.setId(61);
        qEmpty.setTitle("QEmpty");
        qEmpty.setTotalMarks(BigDecimal.ZERO);
        Quiz qNullMarks = new Quiz();
        qNullMarks.setId(62);
        qNullMarks.setTitle("QNull");
        qNullMarks.setTotalMarks(null);
        qNullMarks.setPassingMarks(BigDecimal.valueOf(50));

        Exam eEmpty = new Exam();
        eEmpty.setId(71);
        eEmpty.setTitle("EEmpty");
        eEmpty.setMaxMarks(BigDecimal.ZERO);

        when(quizRepository.findByCourseIdOrderByCreatedAtDesc(100)).thenReturn(Arrays.asList(qEmpty, qNullMarks));
        when(examRepository.findByCourseId(100)).thenReturn(Arrays.asList(eEmpty, exam));

        when(quizAttemptRepository.findPublishedAttemptsByQuizIdAndStudentId(61, 10)).thenReturn(Collections.emptyList());
        QuizAttempt qaNullMarks = new QuizAttempt();
        qaNullMarks.setId(621);
        qaNullMarks.setStudent(student1);
        qaNullMarks.setObtainedMarks(null);
        when(quizAttemptRepository.findPublishedAttemptsByQuizIdAndStudentId(62, 10)).thenReturn(List.of(qaNullMarks));

        when(examAttemptRepository.findPublishedAttemptsByExamIdAndStudentId(71, 10)).thenReturn(Collections.emptyList());
        when(examAttemptRepository.findPublishedAttemptsByExamIdAndStudentId(50, 10)).thenReturn(List.of(eaNull));

        StudentCoursePerformanceReport report = service.getStudentCoursePerformanceReport(100, 10, instructor);
        assertNull(report.getOverallAveragePercentage());
        assertEquals(1, report.getQuizzesAttempted());
        assertEquals(0, report.getQuizzesPassed());
        assertEquals(1, report.getExamsAttempted());
        assertEquals(0, report.getExamsPassed());

        // Now give exam a passing mark and quiz a failing mark
        QuizAttempt qaFail = new QuizAttempt();
        qaFail.setId(622);
        qaFail.setStudent(student1);
        qaFail.setObtainedMarks(BigDecimal.valueOf(20));
        when(quizAttemptRepository.findPublishedAttemptsByQuizIdAndStudentId(62, 10)).thenReturn(List.of(qaFail));

        ExamAttempt eaPass = new ExamAttempt();
        eaPass.setId(503);
        eaPass.setStudent(student1);
        eaPass.setObtainedMarks(BigDecimal.valueOf(85));
        eaPass.setStatus("PUBLISHED");
        eaPass.setIsPublished(true);
        eaPass.setSubmittedAt(LocalDateTime.now());
        when(examAttemptRepository.findPublishedAttemptsByExamIdAndStudentId(50, 10)).thenReturn(List.of(eaPass));

        StudentCoursePerformanceReport report2 = service.getStudentCoursePerformanceReport(100, 10, instructor);
        assertEquals(52.5, report2.getOverallAveragePercentage());
        assertEquals(1, report2.getExamsPassed());
        assertEquals(0, report2.getQuizzesPassed());
    }
}
