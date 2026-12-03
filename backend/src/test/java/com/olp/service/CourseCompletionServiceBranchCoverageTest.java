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
import org.springframework.test.util.ReflectionTestUtils;

import com.olp.dto.CertificateResponse;
import com.olp.dto.CompletionEvaluationResult;
import com.olp.dto.CourseCompletionCriteriaRequest;
import com.olp.entity.Certificate;
import com.olp.entity.Course;
import com.olp.entity.CourseCompletionCriteria;
import com.olp.entity.CourseInstructor;
import com.olp.entity.Lecture;
import com.olp.entity.Lesson;
import com.olp.entity.Quiz;
import com.olp.entity.QuizAttempt;
import com.olp.entity.QuizAttemptStatus;
import com.olp.entity.QuizStatus;
import com.olp.entity.User;
import com.olp.repository.CertificateRepository;
import com.olp.repository.CourseAuditRepository;
import com.olp.repository.CourseCompletionCriteriaRepository;
import com.olp.repository.CourseInstructorRepository;
import com.olp.repository.CourseRepository;
import com.olp.repository.EnrollmentRepository;
import com.olp.repository.LectureProgressRepository;
import com.olp.repository.LectureRepository;
import com.olp.repository.LessonProgressRepository;
import com.olp.repository.LessonRepository;
import com.olp.repository.QuizAttemptRepository;
import com.olp.repository.QuizRepository;
import com.olp.repository.StudentProfileRepository;
import com.olp.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CourseCompletionServiceBranchCoverageTest {

    @Mock private CourseRepository courseRepository;
    @Mock private UserRepository userRepository;
    @Mock private CourseCompletionCriteriaRepository completionCriteriaRepository;
    @Mock private CertificateRepository certificateRepository;
    @Mock private EnrollmentRepository enrollmentRepository;
    @Mock private LessonRepository lessonRepository;
    @Mock private LessonProgressRepository lessonProgressRepository;
    @Mock private LectureRepository lectureRepository;
    @Mock private LectureProgressRepository lectureProgressRepository;
    @Mock private QuizRepository quizRepository;
    @Mock private QuizAttemptRepository quizAttemptRepository;
    @Mock private CourseInstructorRepository courseInstructorRepository;
    @Mock private CourseAuditService courseAuditService;
    @Mock private StudentProfileRepository studentProfileRepository;

    private CourseCompletionService fullService;
    private CourseCompletionService bareService;

    private User instructor;
    private User student;
    private Course course;

    @BeforeEach
    void setUp() {
        fullService = new CourseCompletionService(
                courseRepository, userRepository, completionCriteriaRepository, certificateRepository,
                enrollmentRepository, lessonRepository, lessonProgressRepository, lectureRepository,
                lectureProgressRepository, quizRepository, quizAttemptRepository,
                courseInstructorRepository, courseAuditService
        );
        ReflectionTestUtils.setField(fullService, "studentProfileRepository", studentProfileRepository);

        bareService = new CourseCompletionService(
                courseRepository, userRepository, completionCriteriaRepository, null,
                enrollmentRepository, null, null, null,
                null, null, null, null, null
        );

        instructor = new User();
        instructor.setId(1);
        instructor.setRole("INSTRUCTOR");
        instructor.setAccountStatus("active");

        student = new User();
        student.setId(10);
        student.setName("Alice");
        student.setEmail("alice@olp.com");
        student.setRole("STUDENT");

        course = new Course();
        course.setId(100);
        course.setTitle("Java");
        course.setInstructor(instructor);

        when(courseRepository.findById(100)).thenReturn(Optional.of(course));
        when(userRepository.findById(10)).thenReturn(Optional.of(student));
        when(enrollmentRepository.existsByStudentIdAndCourseId(10, 100)).thenReturn(true);
    }

    @Test
    void evaluate_andIssueCertificate_allNullAndEdgeBranches() {
        assertThrows(IllegalArgumentException.class, () -> fullService.evaluate((Integer) null, 100));
        assertThrows(IllegalArgumentException.class, () -> fullService.evaluate(10, null));
        assertThrows(IllegalArgumentException.class, () -> fullService.issueCertificate((User) null, course));
        assertThrows(IllegalArgumentException.class, () -> fullService.issueCertificate(student, null));
        assertThrows(IllegalArgumentException.class, () -> fullService.issueCertificate((Integer) null, 100));
        assertThrows(IllegalArgumentException.class, () -> fullService.issueCertificate(10, null));

        // bareService: null certificateRepository, null lesson/lecture/quiz repositories
        CourseCompletionCriteria criteria = new CourseCompletionCriteria(course);
        criteria.setMinLessonCompletionPercentage(BigDecimal.ZERO);
        criteria.setLocked(true);
        when(completionCriteriaRepository.findByCourseId(100)).thenReturn(Optional.of(criteria));
        CertificateResponse bareCert = bareService.issueCertificate(student, course);
        assertNotNull(bareCert.getCertificateCode());

        // Existing certificate with null student vs matching student
        Certificate otherCert = new Certificate(course, null, "CODE-0");
        Certificate matchingCert = new Certificate(course, student, "CODE-1");
        when(certificateRepository.findByCourseId(100)).thenReturn(Arrays.asList(otherCert, matchingCert));
        CertificateResponse existingRes = fullService.issueCertificate(student, course);
        assertEquals("CODE-1", existingRes.getCertificateCode());
    }

    @Test
    void evaluateLessonsMandatoryAndQuizzes_branches() {
        CourseCompletionCriteria criteria = new CourseCompletionCriteria(course);
        criteria.setMinLessonCompletionPercentage(BigDecimal.valueOf(50));
        criteria.setMandatoryLessonIdList(List.of(1, 2));
        criteria.setMinQuizPassingPercentage(BigDecimal.valueOf(60));
        when(completionCriteriaRepository.findByCourseId(100)).thenReturn(Optional.of(criteria));

        Lesson l1 = new Lesson(); l1.setId(1); l1.setTitle("L1");
        Lecture lc2 = new Lecture(); lc2.setId(2); lc2.setTitle("LC2");
        when(lessonRepository.findByCourseId(100)).thenReturn(List.of(l1));
        when(lectureRepository.findByCourseIdOrderByOrderIndexAsc(100)).thenReturn(List.of(lc2));
        when(lessonProgressRepository.countCompletedByStudentIdAndLessonIds(eq(10), anySet())).thenReturn(1L);
        when(lectureProgressRepository.countCompletedByStudentIdAndLectureIds(eq(10), anySet())).thenReturn(1L);
        when(lessonProgressRepository.findCompletedLessonIdsByStudentId(eq(10), anySet())).thenReturn(Collections.emptyList());
        when(lectureProgressRepository.findCompletedLectureIdsByStudentId(eq(10), anySet())).thenReturn(Collections.emptyList());

        Quiz qNullMarks = new Quiz(); qNullMarks.setId(11); qNullMarks.setTitle("Q1"); qNullMarks.setPassingMarks(null); qNullMarks.setTotalMarks(null);
        Quiz qZeroMarks = new Quiz(); qZeroMarks.setId(12); qZeroMarks.setTitle("Q2"); qZeroMarks.setPassingMarks(null); qZeroMarks.setTotalMarks(BigDecimal.ZERO);
        Quiz qPctFail = new Quiz(); qPctFail.setId(13); qPctFail.setTitle("Q3"); qPctFail.setPassingMarks(null); qPctFail.setTotalMarks(BigDecimal.valueOf(100));
        when(quizRepository.findByCourseIdAndStatusOrderByCreatedAtDesc(100, QuizStatus.PUBLISHED))
                .thenReturn(Arrays.asList(qNullMarks, qZeroMarks, qPctFail));
        QuizAttempt qa = new QuizAttempt(); qa.setObtainedMarks(BigDecimal.valueOf(40));
        when(quizAttemptRepository.findByQuizIdAndStudentIdAndStatusOrderByAttemptNumberDesc(13, 10, QuizAttemptStatus.SUBMITTED))
                .thenReturn(List.of(qa));

        CompletionEvaluationResult res = fullService.evaluate(10, 100);
        assertFalse(res.isEligible());
        assertFalse(res.isMandatoryLessonsSatisfied());
    }

    @Test
    void criteriaValidation_exportAndCourseResolutionBranches() {
        CourseCompletionCriteriaRequest badPct = new CourseCompletionCriteriaRequest();
        badPct.setMinQuizPassingPercentage(BigDecimal.valueOf(101));
        assertThrows(IllegalArgumentException.class, () -> fullService.configureCompletionCriteria(instructor, 100, badPct));

        CourseCompletionCriteriaRequest badQuizId = new CourseCompletionCriteriaRequest();
        badQuizId.setMandatoryQuizIds(Arrays.asList(null, 999));
        when(quizRepository.findByCourseIdOrderByCreatedAtDesc(100)).thenReturn(Collections.emptyList());
        assertThrows(IllegalArgumentException.class, () -> fullService.configureCompletionCriteria(instructor, 100, badQuizId));

        // getIssuedCertificatesList with startDate > endDate and null dates
        assertThrows(IllegalArgumentException.class,
                () -> fullService.getIssuedCertificatesList(instructor, 100, "2026-12-10", "2026-12-01"));

        // resolveAndVerifyCourseIds when courseId == null with null/deleted primaryCourses & associations
        Course deleted = new Course(); deleted.setId(200); deleted.setDeleted(true);
        when(courseRepository.findByInstructorIdOrderByIdAsc(1))
                .thenReturn(null)
                .thenReturn(Arrays.asList(null, new Course(), deleted, course));
        CourseInstructor ciNull = new CourseInstructor();
        CourseInstructor ciDel = new CourseInstructor(); ciDel.setCourse(deleted);
        when(courseInstructorRepository.findByInstructorId(1))
                .thenReturn(null)
                .thenReturn(Arrays.asList(null, ciNull, ciDel));

        Certificate certNoStudent = new Certificate(course, null, "CODE-X");
        when(certificateRepository.findIssuedCertificatesList(anySet(), isNull(), isNull()))
                .thenReturn(List.of(certNoStudent));

        assertTrue(fullService.getIssuedCertificatesList(instructor, null, null, null).isEmpty());
        assertEquals(1, fullService.getIssuedCertificatesList(instructor, null, null, null).size());
        assertTrue(bareService.getIssuedCertificatesList(instructor, null, null, null).isEmpty());
    }

    @Test
    void evaluateAndCertLock_remainingNullAndMandatoryBranches() {
        // evaluate with mandatory lesson & quiz satisfied vs missing, quiz passing percentage, etc.
        when(enrollmentRepository.existsByStudentIdAndCourseId(2, 100)).thenReturn(true);
        CourseCompletionCriteria criteria = new CourseCompletionCriteria(course);
        criteria.setMinLessonCompletionPercentage(null); // defaults to 100.0
        criteria.setMandatoryLessonIdList(List.of(10));
        criteria.setMandatoryQuizIdList(List.of(20));
        criteria.setMinQuizPassingMarks(BigDecimal.valueOf(5));
        criteria.setMinQuizPassingPercentage(BigDecimal.valueOf(50));
        criteria.setRequireAllQuizzesPassed(true);
        criteria.setLocked(true);
        when(completionCriteriaRepository.findByCourseId(100)).thenReturn(Optional.of(criteria));

        Lesson l1 = new Lesson();
        l1.setId(10);
        l1.setTitle("L1");
        when(lessonRepository.findByCourseId(100)).thenReturn(List.of(l1));
        when(lessonProgressRepository.countCompletedByStudentIdAndLessonIds(eq(2), anySet())).thenReturn(0L);
        when(lessonProgressRepository.findCompletedLessonIdsByStudentId(eq(2), anySet())).thenReturn(Collections.emptyList());

        Quiz q1 = new Quiz();
        q1.setId(20);
        q1.setTitle("Q1");
        q1.setPassingMarks(BigDecimal.valueOf(5));
        q1.setTotalMarks(BigDecimal.TEN);
        when(quizRepository.findByCourseIdOrderByCreatedAtDesc(100)).thenReturn(List.of(q1));
        when(quizAttemptRepository.findByQuizIdAndStudentIdAndStatusOrderByAttemptNumberDesc(20, 2, QuizAttemptStatus.SUBMITTED))
                .thenReturn(Collections.emptyList());

        var eval = fullService.evaluate(student, course);
        assertFalse(eval.isEligible());

        // bareService evaluate & isCriteriaLocked when courseId == null
        assertFalse(bareService.isCriteriaLocked(null));
        assertNotNull(bareService.evaluate(student, course));
    }
}
