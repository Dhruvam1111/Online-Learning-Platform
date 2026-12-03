package com.olp.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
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

import com.olp.dto.CourseDraftRequest;
import com.olp.dto.CoursePrerequisiteRequest;
import com.olp.dto.CourseResponse;
import com.olp.dto.CreateCourseRequest;
import com.olp.dto.UpdateCourseRequest;
import com.olp.entity.Course;
import com.olp.entity.CourseInstructor;
import com.olp.entity.CoursePrerequisite;
import com.olp.entity.CourseStatus;
import com.olp.entity.DiscountType;
import com.olp.entity.User;
import com.olp.repository.CertificateRepository;
import com.olp.repository.CourseAuditRepository;
import com.olp.repository.CourseInstructorRepository;
import com.olp.repository.CoursePrerequisiteRepository;
import com.olp.repository.CourseRepository;
import com.olp.repository.EnrollmentRepository;
import com.olp.repository.InstructorProfileRepository;
import com.olp.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class InstructorCourseServiceBranchCoverageTest {

    @Mock private CourseRepository courseRepository;
    @Mock private UserRepository userRepository;
    @Mock private CourseInstructorRepository courseInstructorRepository;
    @Mock private CoursePrerequisiteRepository coursePrerequisiteRepository;
    @Mock private InstructorProfileRepository instructorProfileRepository;
    @Mock private EnrollmentRepository enrollmentRepository;
    @Mock private CoursePricingService coursePricingService;
    @Mock private CoursePreviewService coursePreviewService;
    @Mock private CourseSubmissionService courseSubmissionService;
    @Mock private CourseAuditService courseAuditService;
    @Mock private CourseAuditRepository courseAuditRepository;
    @Mock private CertificateRepository certificateRepository;

    private InstructorCourseService fullService;
    private InstructorCourseService bareService;

    private User instructor;

    @BeforeEach
    void setUp() {
        fullService = new InstructorCourseService(
                courseRepository, userRepository, courseInstructorRepository, coursePrerequisiteRepository,
                instructorProfileRepository, enrollmentRepository, coursePricingService, coursePreviewService,
                courseSubmissionService, courseAuditService, courseAuditRepository, certificateRepository
        );
        bareService = new InstructorCourseService(courseRepository, userRepository);

        instructor = new User();
        instructor.setId(10);
        instructor.setName("Prof");
        instructor.setEmail("prof@olp.com");
        instructor.setRole("INSTRUCTOR");
        instructor.setAccountStatus("active");

        when(courseRepository.save(any(Course.class))).thenAnswer(inv -> {
            Course c = inv.getArgument(0);
            if (c.getId() == null) {
                c.setId(100);
            }
            return c;
        });
    }

    @Test
    void createCourse_andSaveDraft_allBranches() {
        // createCourse with bareService (no coursePricingService, no courseInstructorRepo, no prereqRepo)
        CreateCourseRequest createReq = new CreateCourseRequest();
        createReq.setTitle("Java");
        createReq.setDescription("Desc");
        createReq.setCategory("CS");
        createReq.setLearningOutcomes(List.of("Learn"));
        createReq.setDiscountType(DiscountType.PERCENTAGE);
        createReq.setDiscountValue(BigDecimal.TEN);
        CourseResponse cr = bareService.createCourse(instructor, createReq);
        assertEquals("Java", cr.getTitle());

        // saveDraft validation branches
        CourseDraftRequest wrongInst = new CourseDraftRequest();
        wrongInst.setInstructorId(999);
        assertThrows(AccessDeniedException.class, () -> fullService.saveDraft(instructor, null, wrongInst));

        CourseDraftRequest mismatchId = new CourseDraftRequest();
        mismatchId.setId(50);
        assertThrows(IllegalArgumentException.class, () -> fullService.saveDraft(instructor, 51, mismatchId));

        // createNewDraft with null request
        CourseResponse nullDraft = bareService.saveDraft(instructor, null);
        assertEquals("Untitled Draft", nullDraft.getTitle());

        // createNewDraft with title > 200, blank title, blank description, category > 100, blank category, pricing
        CourseDraftRequest longTitle = new CourseDraftRequest();
        longTitle.setTitle("a".repeat(201));
        assertThrows(IllegalArgumentException.class, () -> fullService.saveDraft(instructor, longTitle));

        CourseDraftRequest longCat = new CourseDraftRequest();
        longCat.setTitle("   ");
        longCat.setDescription("   ");
        longCat.setCategory("c".repeat(101));
        assertThrows(IllegalArgumentException.class, () -> fullService.saveDraft(instructor, longCat));

        CourseDraftRequest validBareDraft = new CourseDraftRequest();
        validBareDraft.setTitle("   ");
        validBareDraft.setDescription("   ");
        validBareDraft.setCategory("   ");
        validBareDraft.setDiscountType(DiscountType.FIXED);
        validBareDraft.setEnrollmentLimit(10);
        CourseResponse bareDraftRes = bareService.saveDraft(instructor, validBareDraft);
        assertEquals("Untitled Draft", bareDraftRes.getTitle());

        // updateExistingDraft: PUBLISHED/PENDING_REVIEW/ARCHIVED rejected
        Course existing = new Course();
        existing.setId(200);
        existing.setInstructor(instructor);
        existing.setTitle("Old");
        when(courseRepository.findById(200)).thenReturn(Optional.of(existing));

        for (CourseStatus st : List.of(CourseStatus.PUBLISHED, CourseStatus.PENDING_REVIEW, CourseStatus.ARCHIVED)) {
            existing.setStatus(st);
            assertThrows(IllegalStateException.class, () -> fullService.saveDraft(instructor, 200, new CourseDraftRequest()));
        }

        // updateExistingDraft: status null -> DRAFT, blank title when existing.title is null, prereqs with bareService
        existing.setStatus((CourseStatus) null);
        existing.setTitle(null);
        existing.setPrerequisites(null);
        CourseDraftRequest updateDraft = new CourseDraftRequest();
        updateDraft.setTitle("   ");
        updateDraft.setDescription("   ");
        updateDraft.setCategory("   ");
        updateDraft.setLearningOutcomes(List.of("   ", "Outcome 1"));
        CoursePrerequisiteRequest pNull = null;
        CoursePrerequisiteRequest pCourse = new CoursePrerequisiteRequest();
        pCourse.setRequiredCourseId(300);
        Course prereqTarget = new Course();
        prereqTarget.setId(300);
        prereqTarget.setTitle("Prereq 300");
        when(courseRepository.findById(300)).thenReturn(Optional.of(prereqTarget));
        updateDraft.setPrerequisites(Arrays.asList(pNull, pCourse));

        CourseResponse updatedDraft = bareService.saveDraft(instructor, 200, updateDraft);
        assertEquals("Untitled Draft", updatedDraft.getTitle());

        // Title > 200 and Category > 100 in updateExistingDraft
        CourseDraftRequest badUpdate = new CourseDraftRequest();
        badUpdate.setTitle("x".repeat(201));
        assertThrows(IllegalArgumentException.class, () -> fullService.saveDraft(instructor, 200, badUpdate));

        badUpdate.setTitle("Valid");
        badUpdate.setCategory("y".repeat(101));
        assertThrows(IllegalArgumentException.class, () -> fullService.saveDraft(instructor, 200, badUpdate));
    }

    @Test
    void updateCourse_andDeleteCourse_pricingAndAuditBranches() {
        Course course = new Course();
        course.setId(100);
        course.setInstructor(instructor);
        course.setTitle("Java");
        course.setDescription("Desc");
        course.setCategory("CS");
        course.setStatus(CourseStatus.DRAFT);
        course.setPrice(BigDecimal.TEN);
        course.setDiscountType(DiscountType.PERCENTAGE);
        course.setDiscountValue(BigDecimal.ONE);
        LocalDateTime now = LocalDateTime.now();
        course.setDiscountStartDate(now);
        course.setDiscountEndDate(now.plusDays(1));
        course.setEnrollmentLimit(50);
        when(courseRepository.findById(100)).thenReturn(Optional.of(course));

        // Unchanged pricing fields with bareService (coursePricingService == null)
        UpdateCourseRequest sameReq = new UpdateCourseRequest();
        sameReq.setTitle("Java");
        sameReq.setPrice(BigDecimal.TEN);
        sameReq.setDiscountType(DiscountType.PERCENTAGE);
        sameReq.setDiscountValue(BigDecimal.ONE);
        sameReq.setDiscountStartDate(now);
        sameReq.setDiscountEndDate(now.plusDays(1));
        sameReq.setEnrollmentLimit(50);
        bareService.updateCourse(instructor, 100, sameReq);

        // Changed pricing fields from null to non-null with fullService
        course.setPrice(null);
        course.setDiscountType(null);
        course.setDiscountValue(null);
        course.setDiscountStartDate(null);
        course.setDiscountEndDate(null);
        course.setEnrollmentLimit(null);
        fullService.updateCourse(instructor, 100, sameReq);

        // deleteCourse with bareService and fullService (blank reason vs non-blank reason)
        bareService.deleteCourse(instructor, 100, true, null);
        course.setDeleted(false);
        fullService.deleteCourse(instructor, 100, true, "   ");
        course.setDeleted(false);
        fullService.deleteCourse(instructor, 100, true, "No longer needed");
    }

    @Test
    void associatedCourses_andPrerequisites_branches() {
        fullService.validateContentPolicy("title", null);
        fullService.validateContentPolicy("title", "   ");
        assertThrows(IllegalArgumentException.class,
                () -> fullService.validateContentPolicy("title", "Earn an accredited degree fast"));

        // findAllAssociatedCourses with null lists, null elements, deleted courses
        Course deleted = new Course();
        deleted.setId(5);
        deleted.setDeleted(true);
        when(courseRepository.findByInstructorIdOrderByIdAsc(10))
                .thenReturn(Arrays.asList(null, new Course(), deleted));
        CourseInstructor ciNullCourse = new CourseInstructor();
        CourseInstructor ciDeleted = new CourseInstructor();
        ciDeleted.setCourse(deleted);
        when(courseInstructorRepository.findByInstructorId(10))
                .thenReturn(Arrays.asList(null, ciNullCourse, ciDeleted));
        assertTrue(fullService.getInstructorCourses(instructor).isEmpty());

        // Prerequisite validation branches
        CourseDraftRequest req = new CourseDraftRequest();
        req.setTitle("Test");

        CoursePrerequisiteRequest badType = new CoursePrerequisiteRequest();
        badType.setType("OTHER");
        req.setPrerequisites(List.of(badType));
        assertThrows(IllegalArgumentException.class, () -> fullService.saveDraft(instructor, req));

        CoursePrerequisiteRequest longTitle = new CoursePrerequisiteRequest();
        longTitle.setType("SKILL");
        longTitle.setTitle("t".repeat(201));
        req.setPrerequisites(List.of(longTitle));
        assertThrows(IllegalArgumentException.class, () -> fullService.saveDraft(instructor, req));

        CoursePrerequisiteRequest longDesc = new CoursePrerequisiteRequest();
        longDesc.setType("SKILL");
        longDesc.setTitle("Valid");
        longDesc.setDescription("d".repeat(501));
        req.setPrerequisites(List.of(longDesc));
        assertThrows(IllegalArgumentException.class, () -> fullService.saveDraft(instructor, req));

        CoursePrerequisiteRequest missingCourseIdAndTitle = new CoursePrerequisiteRequest();
        missingCourseIdAndTitle.setType("COURSE");
        missingCourseIdAndTitle.setTitle("   ");
        req.setPrerequisites(List.of(missingCourseIdAndTitle));
        assertThrows(IllegalArgumentException.class, () -> fullService.saveDraft(instructor, req));

        CoursePrerequisiteRequest nonPositiveCourseId = new CoursePrerequisiteRequest();
        nonPositiveCourseId.setType("COURSE");
        nonPositiveCourseId.setRequiredCourseId(0);
        req.setPrerequisites(List.of(nonPositiveCourseId));
        assertThrows(IllegalArgumentException.class, () -> fullService.saveDraft(instructor, req));

        CoursePrerequisiteRequest blankSkillTitle = new CoursePrerequisiteRequest();
        blankSkillTitle.setType("SKILL");
        blankSkillTitle.setTitle("   ");
        req.setPrerequisites(List.of(blankSkillTitle));
        assertThrows(IllegalArgumentException.class, () -> fullService.saveDraft(instructor, req));

        // persistPrerequisites when requiredCourseEntity is null (findById returns empty after validation)
        CoursePrerequisiteRequest validCoursePrereq = new CoursePrerequisiteRequest();
        validCoursePrereq.setType("COURSE");
        validCoursePrereq.setRequiredCourseId(400);
        Course c400 = new Course();
        c400.setId(400);
        c400.setTitle("C400");
        when(courseRepository.findById(400)).thenReturn(Optional.of(c400)).thenReturn(Optional.empty());
        when(coursePrerequisiteRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        req.setPrerequisites(List.of(validCoursePrereq));
        fullService.saveDraft(instructor, req);
    }
}
