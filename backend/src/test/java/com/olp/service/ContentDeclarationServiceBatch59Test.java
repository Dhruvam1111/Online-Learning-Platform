package com.olp.service;

import com.olp.entity.*;
import com.olp.repository.*;
import com.olp.dto.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import java.util.*;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ContentDeclarationServiceBatch59Test {
    private final ContentDeclarationRepository declarations = mock(ContentDeclarationRepository.class);
    private final CourseRepository courses = mock(CourseRepository.class);
    private final LessonRepository lessons = mock(LessonRepository.class);
    private final ContentDeclarationService service = new ContentDeclarationService(declarations, courses, lessons,
            mock(CourseInstructorRepository.class), mock(UserRepository.class));

    @Test void missingIdentifiersRejected() {
        assertAll(
            () -> assertThrows(IllegalArgumentException.class, () -> service.getDeclarationsByCourse(null, null)),
            () -> assertThrows(IllegalArgumentException.class, () -> service.getDeclarationByLesson(null, null)),
            () -> assertThrows(IllegalArgumentException.class, () -> service.getDeclarationById(null, null)),
            () -> assertThrows(IllegalArgumentException.class, () -> service.respondToTakedown(null, null, null)),
            () -> assertThrows(IllegalArgumentException.class, () -> service.removeContent(null, null)),
            () -> assertThrows(IllegalArgumentException.class, () -> service.replaceContent(null, null, null)),
            () -> assertThrows(IllegalArgumentException.class, () -> service.checkDeclarationStatus(null, null, null)));
        verifyNoInteractions(declarations, courses, lessons);
    }
    @Test void missingDeclarationRequestRejected() {
        User user = mock(User.class);
        when(user.getRole()).thenReturn("instructor");
        assertThrows(IllegalArgumentException.class, () -> service.declareContent(user, null));
        assertThrows(IllegalArgumentException.class, () -> service.declareContent(user, new ContentDeclarationRequest()));
        verifyNoInteractions(declarations, courses);
    }
    @Test void orphanLessonCannotResolveCourse() {
        Lesson lesson = mock(Lesson.class);
        when(lessons.findById(3)).thenReturn(Optional.of(lesson));
        assertThrows(ResourceNotFoundException.class, () -> service.getDeclarationByLesson(3, null));
        verifyNoInteractions(courses, declarations);
    }
    @Test void missingCourseAndLessonAreNotDeclared() {
        assertFalse(service.isDeclared(null, null));
        verifyNoInteractions(declarations);
    }
    @Test void unauthenticatedCourseLookupRejected() {
        when(courses.findById(3)).thenReturn(Optional.of(mock(Course.class)));
        assertThrows(AccessDeniedException.class, () -> service.getDeclarationsByCourse(3, null));
        verifyNoInteractions(declarations);
    }
    @Test void unflaggedDeclarationCannotBeReplaced() {
        User user = mock(User.class);
        when(user.getRole()).thenReturn("admin");
        ContentDeclaration declaration = mock(ContentDeclaration.class);
        when(declaration.getTakedownStatus()).thenReturn(TakedownStatus.NONE);
        when(declarations.findById(3)).thenReturn(Optional.of(declaration));
        assertThrows(IllegalStateException.class, () -> service.replaceContent(3, user, null));
        verify(declarations, never()).save(any(ContentDeclaration.class));
    }
}
