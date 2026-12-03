package com.olp.service;

import com.olp.dto.ContentRemovalResponse;
import com.olp.dto.SupplementaryMaterialResponse;
import com.olp.entity.*;
import com.olp.exception.ResourceNotFoundException;
import com.olp.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SupplementaryMaterialServiceBatch48Test {

    @Mock
    private LectureMaterialRepository materialRepository;
    @Mock
    private LessonRepository lessonRepository;
    @Mock
    private CourseModuleRepository moduleRepository;
    @Mock
    private LectureRepository lectureRepository;
    @Mock
    private CourseInstructorRepository courseInstructorRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private MaterialStorageService materialStorageService;
    @Mock
    private VirusScanner virusScanner;
    @Mock
    private ContentDeclarationService contentDeclarationService;
    @Mock
    private LectureProgressRepository lectureProgressRepository;
    @Mock
    private LessonProgressRepository lessonProgressRepository;
    @Mock
    private CourseCompletionCriteriaRepository courseCompletionCriteriaRepository;

    @InjectMocks
    private SupplementaryMaterialService materialService;

    private User instructor;
    private User coInstructor;
    private User otherInstructor;
    private User admin;
    private User student;
    private Course course;
    private CourseModule module;
    private CourseSection section;
    private Lesson lesson;

    @BeforeEach
    void setUp() {
        instructor = new User("Dr. Chen", "chen@olp.com", "hash", "instructor");
        instructor.setId(10);

        coInstructor = new User("Dr. Co", "co@olp.com", "hash", "instructor");
        coInstructor.setId(11);

        otherInstructor = new User("Dr. Stranger", "stranger@olp.com", "hash", "instructor");
        otherInstructor.setId(12);

        admin = new User("Admin", "admin@olp.com", "hash", "admin");
        admin.setId(1);

        student = new User("Student", "student@olp.com", "hash", "student");
        student.setId(20);

        course = new Course();
        course.setId(100);
        course.setTitle("Distributed Systems");
        course.setInstructor(instructor);

        module = new CourseModule();
        module.setId(200);
        module.setCourse(course);

        section = new CourseSection();
        section.setId(300);
        section.setModule(module);

        lesson = new Lesson();
        lesson.setId(400);
        lesson.setTitle("Raft Consensus Algorithm");
        lesson.setLessonType(LessonType.MATERIAL);
        lesson.setSection(section);
    }


    @Test void missingMaterialCannotBeReplaced() {
        assertThrows(ResourceNotFoundException.class, () -> materialService.replaceMaterialFile(instructor, 999, null));
        verifyNoInteractions(materialStorageService);
    }
    @Test void replaceRequiresInstructorAndMaterialId() {
        assertThrows(AccessDeniedException.class, () -> materialService.replaceMaterialFile(null, 1, null));
        assertThrows(AccessDeniedException.class, () -> materialService.replaceMaterialFile(student, 1, null));
        assertThrows(IllegalArgumentException.class, () -> materialService.replaceMaterialFile(instructor, null, null));
        verifyNoInteractions(materialRepository);
    }
    @Test void removedMaterialCannotBeReadOrReplaced() {
        LectureMaterial material = mock(LectureMaterial.class);
        when(material.getDeletedAt()).thenReturn(java.time.LocalDateTime.now());
        when(materialRepository.findById(1)).thenReturn(Optional.of(material));
        assertThrows(ResourceNotFoundException.class, () -> materialService.getMaterialById(instructor, 1));
        assertThrows(ResourceNotFoundException.class, () -> materialService.replaceMaterialFile(instructor, 1, null));
        assertThrows(ResourceNotFoundException.class, () -> materialService.removeMaterial(instructor, 1));
        verifyNoInteractions(materialStorageService);
    }
    @Test void materialWithoutHierarchyIsRejected() {
        LectureMaterial material = mock(LectureMaterial.class);
        when(materialRepository.findById(1)).thenReturn(Optional.of(material));
        assertThrows(ResourceNotFoundException.class, () -> materialService.getMaterialById(instructor, 1));
    }
    @Test void deletedMaterialExcludedFromLessonList() {
        LectureMaterial deleted = mock(LectureMaterial.class);
        when(deleted.getDeletedAt()).thenReturn(java.time.LocalDateTime.now());
        when(lessonRepository.findById(400)).thenReturn(Optional.of(lesson));
        when(materialRepository.findByLessonId(400)).thenReturn(List.of(deleted));
        assertTrue(materialService.getMaterialsByLesson(instructor, 400).isEmpty());
    }
    @Test void deletedMaterialExcludedFromModuleList() {
        LectureMaterial deleted = mock(LectureMaterial.class);
        when(deleted.getDeletedAt()).thenReturn(java.time.LocalDateTime.now());
        when(moduleRepository.findById(200)).thenReturn(Optional.of(module));
        when(materialRepository.findByModuleId(200)).thenReturn(List.of(deleted));
        assertTrue(materialService.getMaterialsByModule(instructor, 200).isEmpty());
    }

}
