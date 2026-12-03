package com.olp.service;

import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import java.util.*;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SupplementaryMaterialServiceBatch111Test {
    @Mock LectureMaterialRepository materialRepository;
    @Mock LessonRepository lessonRepository;
    @Mock CourseModuleRepository moduleRepository;
    @Mock LectureRepository lectureRepository;
    @Mock CourseInstructorRepository courseInstructorRepository;
    @Mock UserRepository userRepository;
    @Mock MaterialStorageService materialStorageService;
    @Mock VirusScanner virusScanner;
    @Mock ContentDeclarationService contentDeclarationService;
    @Mock LectureProgressRepository lectureProgressRepository;
    @Mock LessonProgressRepository lessonProgressRepository;
    @Mock CourseCompletionCriteriaRepository courseCompletionCriteriaRepository;
    @InjectMocks SupplementaryMaterialService service;
    private User admin() { User u = new User("Admin", "admin@example.test", "unused", "admin"); u.setId(1); return u; }

    @Test void missingLesson() {
        assertEquals("Lesson not found with id: 41", assertThrows(ResourceNotFoundException.class, () -> service.getMaterialsByLesson(admin(), 41)).getMessage());
    }
    @Test void missingModule() {
        assertEquals("Module not found with id: 41", assertThrows(ResourceNotFoundException.class, () -> service.getMaterialsByModule(admin(), 41)).getMessage());
    }
    @Test void missingMaterial() {
        assertEquals("Material not found with id: 41", assertThrows(ResourceNotFoundException.class, () -> service.getMaterialById(admin(), 41)).getMessage());
    }
    @Test void missingReorderLesson() {
        assertEquals("Lesson not found with id: 41", assertThrows(ResourceNotFoundException.class, () -> service.reorderMaterialsInLesson(admin(), 41, List.of(1))).getMessage());
    }
    @Test void missingUploadLesson() {
        assertEquals("Lesson not found with id: 41", assertThrows(ResourceNotFoundException.class, () -> service.uploadMaterial(admin(), 41, null, null, "Notes", null)).getMessage());
    }
    @Test void missingUploadModule() {
        assertEquals("Module not found with id: 41", assertThrows(ResourceNotFoundException.class, () -> service.uploadMaterial(admin(), null, 41, null, "Notes", null)).getMessage());
    }
    @Test void missingAuthenticatedEmail() {
        Authentication a = mock(Authentication.class); when(a.getPrincipal()).thenReturn("unknown"); when(a.getName()).thenReturn("unknown@example.test");
        assertEquals("User not found with email: unknown@example.test", assertThrows(ResourceNotFoundException.class, () -> service.resolveUser(a)).getMessage());
    }
}
