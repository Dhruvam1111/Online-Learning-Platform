package com.olp.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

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

import com.olp.dto.CourseModuleRequest;
import com.olp.dto.CourseSectionRequest;
import com.olp.dto.LessonRequest;
import com.olp.dto.ReorderStructureRequest;
import com.olp.entity.Course;
import com.olp.entity.CourseModule;
import com.olp.entity.CourseSection;
import com.olp.entity.CourseStatus;
import com.olp.entity.Lesson;
import com.olp.entity.LessonType;
import com.olp.entity.User;
import com.olp.repository.CourseInstructorRepository;
import com.olp.repository.CourseModuleRepository;
import com.olp.repository.CourseRepository;
import com.olp.repository.CourseSectionRepository;
import com.olp.repository.LessonRepository;
import com.olp.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CourseStructureServiceBranchCoverageTest {

    @Mock private CourseRepository courseRepository;
    @Mock private CourseModuleRepository courseModuleRepository;
    @Mock private CourseSectionRepository courseSectionRepository;
    @Mock private LessonRepository lessonRepository;
    @Mock private CourseInstructorRepository courseInstructorRepository;
    @Mock private UserRepository userRepository;
    @Mock private CourseSubmissionService courseSubmissionService;
    @Mock private CourseAuditService courseAuditService;

    private CourseStructureService service;
    private User instructor;
    private Course course;
    private CourseModule module;
    private CourseSection section;
    private Lesson lesson;

    @BeforeEach
    void setUp() {
        service = new CourseStructureService(
                courseRepository, courseModuleRepository, courseSectionRepository, lessonRepository,
                courseInstructorRepository, userRepository, courseSubmissionService, courseAuditService
        );
        instructor = new User(); instructor.setId(1); instructor.setRole("INSTRUCTOR"); instructor.setAccountStatus("active");
        course = new Course(); course.setId(100); course.setTitle("Java"); course.setInstructor(instructor); course.setStatus(CourseStatus.DRAFT);
        module = new CourseModule(course, "M1", "Desc", 1); module.setId(10);
        section = new CourseSection(module, "S1", "Desc", 1); section.setId(20);
        lesson = new Lesson(section, "L1", LessonType.VIDEO, "c", "u", 5, 1, null); lesson.setId(30);

        when(courseRepository.findById(100)).thenReturn(Optional.of(course));
        when(courseModuleRepository.findByIdAndCourseId(10, 100)).thenReturn(Optional.of(module));
        when(courseSectionRepository.findByIdAndModuleId(20, 10)).thenReturn(Optional.of(section));
        when(lessonRepository.findByIdAndSectionId(30, 20)).thenReturn(Optional.of(lesson));
        when(courseModuleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(courseSectionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(lessonRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void moduleSectionLesson_nullBlankAndOrderIndexBranches() {
        // getCourseStructure with null status
        course.setStatus((CourseStatus) null);
        when(courseModuleRepository.findByCourseIdOrderByOrderIndexAsc(100)).thenReturn(Collections.emptyList());
        assertNull(service.getCourseStructure(instructor, 100).getCourseStatus());
        course.setStatus(CourseStatus.DRAFT);

        // Module: null/blank/missing request, orderIndex <= 0, null description
        assertThrows(IllegalArgumentException.class, () -> service.createModule(instructor, 100, null));
        CourseModuleRequest blankMod = new CourseModuleRequest(); blankMod.setTitle("   ");
        assertThrows(IllegalArgumentException.class, () -> service.createModule(instructor, 100, blankMod));
        blankMod.setTitle("M"); blankMod.setOrderIndex(0); blankMod.setDescription(null);
        assertNotNull(service.createModule(instructor, 100, blankMod));

        assertThrows(IllegalArgumentException.class, () -> service.updateModule(instructor, 100, 10, null));
        CourseModuleRequest upMod = new CourseModuleRequest(); upMod.setTitle(null);
        assertThrows(IllegalArgumentException.class, () -> service.updateModule(instructor, 100, 10, upMod));
        upMod.setTitle("   ");
        assertThrows(IllegalArgumentException.class, () -> service.updateModule(instructor, 100, 10, upMod));
        upMod.setTitle("M2"); upMod.setOrderIndex(0);
        assertNotNull(service.updateModule(instructor, 100, 10, upMod));

        // reorderModules: null, null orderedIds, empty orderedIds
        assertThrows(IllegalArgumentException.class, () -> service.reorderModules(instructor, 100, null));
        ReorderStructureRequest emptyReorder = new ReorderStructureRequest();
        assertThrows(IllegalArgumentException.class, () -> service.reorderModules(instructor, 100, emptyReorder));
        emptyReorder.setOrderedIds(Collections.emptyList());
        assertThrows(IllegalArgumentException.class, () -> service.reorderModules(instructor, 100, emptyReorder));

        // Section: null/blank/orderIndex <= 0/null description
        assertThrows(IllegalArgumentException.class, () -> service.createSection(instructor, 100, 10, null));
        CourseSectionRequest secReq = new CourseSectionRequest(); secReq.setTitle(null);
        assertThrows(IllegalArgumentException.class, () -> service.createSection(instructor, 100, 10, secReq));
        secReq.setTitle("   ");
        assertThrows(IllegalArgumentException.class, () -> service.createSection(instructor, 100, 10, secReq));
        secReq.setTitle("S"); secReq.setOrderIndex(0); secReq.setDescription(null);
        assertNotNull(service.createSection(instructor, 100, 10, secReq));

        assertThrows(IllegalArgumentException.class, () -> service.updateSection(instructor, 100, 10, 20, null));
        secReq.setTitle(null);
        assertThrows(IllegalArgumentException.class, () -> service.updateSection(instructor, 100, 10, 20, secReq));
        secReq.setTitle("   ");
        assertThrows(IllegalArgumentException.class, () -> service.updateSection(instructor, 100, 10, 20, secReq));
        secReq.setTitle("S2"); secReq.setDescription("D"); secReq.setOrderIndex(2);
        assertNotNull(service.updateSection(instructor, 100, 10, 20, secReq));
        secReq.setOrderIndex(0);
        assertNotNull(service.updateSection(instructor, 100, 10, 20, secReq));

        // reorderSections: null, null orderedIds, empty orderedIds
        assertThrows(IllegalArgumentException.class, () -> service.reorderSections(instructor, 100, 10, null));
        ReorderStructureRequest secReorder = new ReorderStructureRequest();
        assertThrows(IllegalArgumentException.class, () -> service.reorderSections(instructor, 100, 10, secReorder));
        secReorder.setOrderedIds(Collections.emptyList());
        assertThrows(IllegalArgumentException.class, () -> service.reorderSections(instructor, 100, 10, secReorder));

        // Lesson: null/blank/orderIndex <= 0/null content & url
        assertThrows(IllegalArgumentException.class, () -> service.createLesson(instructor, 100, 10, 20, null));
        LessonRequest lesReq = new LessonRequest(); lesReq.setTitle(null);
        assertThrows(IllegalArgumentException.class, () -> service.createLesson(instructor, 100, 10, 20, lesReq));
        lesReq.setTitle("   ");
        assertThrows(IllegalArgumentException.class, () -> service.createLesson(instructor, 100, 10, 20, lesReq));
        lesReq.setTitle("L"); lesReq.setLessonType("VIDEO"); lesReq.setOrderIndex(0); lesReq.setContent(null);
        assertNotNull(service.createLesson(instructor, 100, 10, 20, lesReq));

        assertThrows(IllegalArgumentException.class, () -> service.updateLesson(instructor, 100, 10, 20, 30, null));
        lesReq.setTitle(null);
        assertThrows(IllegalArgumentException.class, () -> service.updateLesson(instructor, 100, 10, 20, 30, lesReq));
        lesReq.setTitle("   ");
        assertThrows(IllegalArgumentException.class, () -> service.updateLesson(instructor, 100, 10, 20, 30, lesReq));

        // updateLesson with all fields null/blank vs all populated
        LessonRequest upLesMin = new LessonRequest();
        upLesMin.setTitle("L2");
        upLesMin.setLessonType("   ");
        upLesMin.setOrderIndex(0);
        assertNotNull(service.updateLesson(instructor, 100, 10, 20, 30, upLesMin));

        LessonRequest upLesFull = new LessonRequest();
        upLesFull.setTitle("L3");
        upLesFull.setLessonType("MATERIAL");
        upLesFull.setContent("body");
        upLesFull.setContentUrl("https://url");
        upLesFull.setDurationMinutes(10);
        upLesFull.setMetadata("{}");
        upLesFull.setOrderIndex(2);
        assertNotNull(service.updateLesson(instructor, 100, 10, 20, 30, upLesFull));

        // reorderLessons: null, null orderedIds, empty orderedIds
        assertThrows(IllegalArgumentException.class, () -> service.reorderLessons(instructor, 100, 10, 20, null));
        ReorderStructureRequest lesReorder = new ReorderStructureRequest();
        assertThrows(IllegalArgumentException.class, () -> service.reorderLessons(instructor, 100, 10, 20, lesReorder));
        lesReorder.setOrderedIds(Collections.emptyList());
        assertThrows(IllegalArgumentException.class, () -> service.reorderLessons(instructor, 100, 10, 20, lesReorder));
    }
}
