package com.olp.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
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

import com.olp.dto.CourseSubmissionRequest;
import com.olp.entity.Course;
import com.olp.entity.CourseModule;
import com.olp.entity.CourseSection;
import com.olp.entity.CourseStatus;
import com.olp.entity.Lecture;
import com.olp.entity.Lesson;
import com.olp.entity.User;
import com.olp.repository.CourseInstructorRepository;
import com.olp.repository.CourseModuleRepository;
import com.olp.repository.CourseRepository;
import com.olp.repository.CourseSectionRepository;
import com.olp.repository.CourseSubmissionRepository;
import com.olp.repository.LectureRepository;
import com.olp.repository.LessonRepository;
import com.olp.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CourseSubmissionServiceBranchCoverageTest {

    @Mock private CourseRepository courseRepository;
    @Mock private CourseSubmissionRepository courseSubmissionRepository;
    @Mock private CourseModuleRepository courseModuleRepository;
    @Mock private CourseSectionRepository courseSectionRepository;
    @Mock private LessonRepository lessonRepository;
    @Mock private LectureRepository lectureRepository;
    @Mock private CourseInstructorRepository courseInstructorRepository;
    @Mock private UserRepository userRepository;

    private CourseSubmissionService fullService;
    private CourseSubmissionService bareService;
    private User instructor;
    private Course course;

    @BeforeEach
    void setUp() {
        fullService = new CourseSubmissionService(
                courseRepository, courseSubmissionRepository, courseModuleRepository,
                courseSectionRepository, lessonRepository, lectureRepository,
                courseInstructorRepository, userRepository);
        bareService = new CourseSubmissionService(
                courseRepository, courseSubmissionRepository, null,
                null, null, null, null, userRepository);

        instructor = new User("Inst", "inst@olp.com", "pw", "instructor");
        instructor.setId(1);
        instructor.setAccountStatus("active");

        course = new Course();
        course.setId(10);
        course.setTitle("Java");
        course.setDescription("Desc");
        course.setPrice(BigDecimal.TEN);
        course.setStatus(CourseStatus.DRAFT);
        course.setInstructor(instructor);

        when(courseRepository.findById(10)).thenReturn(Optional.of(course));
        when(courseSubmissionRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(courseRepository.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void submitResubmitAndTriggerReReview_nullRepoAndStatusBranches() {
        CourseModule mod = new CourseModule();
        mod.setId(100);
        CourseSection sec = new CourseSection();
        sec.setId(200);
        Lesson lesson = new Lesson();
        lesson.setId(300);
        sec.setLessons(List.of(lesson));
        mod.setSections(List.of(sec));
        course.setModules(List.of(mod));

        // bareService submitCourseForReview
        assertNotNull(bareService.submitCourseForReview(instructor, 10, null));

        // resubmitCourse when status is null -> throws
        course.setStatus((CourseStatus) null);
        assertThrows(IllegalStateException.class, () -> fullService.resubmitCourse(instructor, 10, null));

        // bareService resubmitCourse when CHANGES_REQUESTED
        course.setStatus(CourseStatus.CHANGES_REQUESTED);
        assertNotNull(bareService.resubmitCourse(instructor, 10, null));

        // triggerReReview with bareService & null modules & null reason
        Course noMods = new Course();
        noMods.setId(11);
        noMods.setTitle("NoMods");
        noMods.setModules(null);
        assertNotNull(bareService.triggerReReview(instructor, noMods, null));
    }

    @Test
    void validateCourseForSubmission_allStructuralAndContentBranches() {
        course.setTitle("Untitled Draft");
        assertThrows(IllegalArgumentException.class, () -> fullService.validateCourseForSubmission(course));
        course.setTitle("Java");

        // bareService with null modules & empty modules
        course.setModules(null);
        assertThrows(IllegalStateException.class, () -> bareService.validateCourseForSubmission(course));
        course.setModules(Collections.emptyList());
        assertThrows(IllegalStateException.class, () -> bareService.validateCourseForSubmission(course));

        // bareService with mod.sections == null, then non-null with sec.lessons == null, then empty lessons
        CourseModule mod = new CourseModule();
        mod.setId(null);
        mod.setSections(null);
        course.setModules(List.of(mod));
        assertThrows(IllegalStateException.class, () -> bareService.validateCourseForSubmission(course));

        CourseSection sec = new CourseSection();
        sec.setId(null);
        sec.setLessons(null);
        mod.setSections(List.of(sec));
        assertThrows(IllegalStateException.class, () -> bareService.validateCourseForSubmission(course));

        sec.setLessons(Collections.emptyList());
        assertThrows(IllegalStateException.class, () -> bareService.validateCourseForSubmission(course));

        // fullService with null lectures vs empty lectures vs non-empty lectures
        when(courseModuleRepository.findByCourseIdOrderByOrderIndexAsc(10)).thenReturn(List.of(mod));
        when(lectureRepository.findByCourseIdOrderByOrderIndexAsc(10)).thenReturn(null);
        assertThrows(IllegalStateException.class, () -> fullService.validateCourseForSubmission(course));

        when(lectureRepository.findByCourseIdOrderByOrderIndexAsc(10)).thenReturn(Collections.emptyList());
        assertThrows(IllegalStateException.class, () -> fullService.validateCourseForSubmission(course));

        when(lectureRepository.findByCourseIdOrderByOrderIndexAsc(10)).thenReturn(List.of(new Lecture()));
        assertDoesNotThrow(() -> fullService.validateCourseForSubmission(course));

        // course.getId() == null with fullService
        course.setId(null);
        sec.setLessons(List.of(new Lesson()));
        assertDoesNotThrow(() -> fullService.validateCourseForSubmission(course));
    }

    @Test
    void verifyCourseAccess_nullInstructorAndNullCoRepo() {
        course.setInstructor(null);
        assertThrows(AccessDeniedException.class, () -> bareService.submitCourseForReview(instructor, 10, new CourseSubmissionRequest()));
    }
}
