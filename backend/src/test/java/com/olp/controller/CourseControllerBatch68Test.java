package com.olp.controller;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import com.olp.dto.CoursePreviewResponse;
import com.olp.entity.User;
import com.olp.service.CourseCatalogService;
import com.olp.service.CoursePreviewService;
import org.springframework.security.core.Authentication;
import static org.mockito.Mockito.*;

class CourseControllerBatch68Test {
    @Test
    void twoArgumentConstructorSupportsCoursePreview() {
        CourseCatalogService catalog = mock(CourseCatalogService.class);
        CoursePreviewService preview = mock(CoursePreviewService.class);
        Authentication auth = mock(Authentication.class);
        User user = mock(User.class);
        CoursePreviewResponse expected = new CoursePreviewResponse();
        when(catalog.resolveUser(auth)).thenReturn(user);
        when(preview.previewCourseAsStudent(user, 7)).thenReturn(expected);
        var result = new CourseController(catalog, preview).previewCourse(7, auth);
        assertEquals(200, result.getStatusCode().value());
        assertSame(expected, result.getBody());
        verify(preview).previewCourseAsStudent(user, 7);
    }
}
