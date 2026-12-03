package com.olp.service;

import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.exception.ResourceNotFoundException;
import com.olp.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CourseStructureServiceBatch48Test {

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private CourseModuleRepository courseModuleRepository;

    @Mock
    private CourseSectionRepository courseSectionRepository;

    @Mock
    private LessonRepository lessonRepository;

    @Mock
    private CourseInstructorRepository courseInstructorRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CourseStructureService service;

    private User owner;
    private User coInstructor;
    private User stranger;
    private User pendingInstructor;
    private User student;
    private Course course;

    @BeforeEach
    void setUp() {
        owner = new User("Dr. Owner", "owner@olp.com", "hash", "instructor", "active");
        owner.setId(1);

        coInstructor = new User("Dr. Co", "co@olp.com", "hash", "instructor", "active");
        coInstructor.setId(2);

        stranger = new User("Dr. Stranger", "stranger@olp.com", "hash", "instructor", "active");
        stranger.setId(3);

        pendingInstructor = new User("Dr. Pending", "pending@olp.com", "hash", "instructor", "pending");
        pendingInstructor.setId(4);

        student = new User("Sam Student", "student@olp.com", "hash", "student", "active");
        student.setId(5);

        course = new Course(owner, "Full Stack Web Development", "Description", CourseStatus.DRAFT);
        course.setId(10);
    }

    private void stubCourseAccess() {
        when(courseRepository.findById(10)).thenReturn(Optional.of(course));
    }

    // =========================================================================
    // AUTHORIZATION TESTS
    // =========================================================================


    private CourseModule givenModule() {
        stubCourseAccess();
        CourseModule module = new CourseModule(course, "Module", null, 1);
        module.setId(101);
        when(courseModuleRepository.findByIdAndCourseId(101, 10)).thenReturn(Optional.of(module));
        return module;
    }
    @Test void courseIdRequired() {
        assertThrows(IllegalArgumentException.class, () -> service.verifyCourseAssociation(null, owner));
    }
    @Test void moduleIdRequired() {
        stubCourseAccess();
        assertThrows(IllegalArgumentException.class, () -> service.getModule(owner, 10, null));
    }
    @Test void sectionIdRequired() {
        givenModule();
        assertThrows(IllegalArgumentException.class, () -> service.getSection(owner, 10, 101, null));
    }
    @Test void emptySectionsAreReturned() {
        givenModule();
        assertTrue(service.getSections(owner, 10, 101).isEmpty());
        verify(courseSectionRepository).findByModuleIdOrderByOrderIndexAsc(101);
    }
    @Test void reorderRequiresNonemptyIds() {
        givenModule();
        assertThrows(IllegalArgumentException.class, () -> service.reorderSections(owner, 10, 101, null));
        assertThrows(IllegalArgumentException.class, () -> service.reorderSections(owner, 10, 101, new ReorderStructureRequest(List.of())));
        assertThrows(IllegalArgumentException.class, () -> service.reorderSections(owner, 10, 101, new ReorderStructureRequest(List.of(2,2))));
    }
    @Test void lessonListCanBeEmpty() {
        CourseModule module = givenModule();
        CourseSection section = new CourseSection(module, "Section", null, 1);
        section.setId(201);
        when(courseSectionRepository.findByIdAndModuleId(201, 101)).thenReturn(Optional.of(section));
        assertTrue(service.getLessons(owner, 10, 101, 201).isEmpty());
        verify(lessonRepository).findBySectionIdOrderByOrderIndexAsc(201);
    }

}
