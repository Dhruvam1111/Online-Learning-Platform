package com.olp.controller;

import com.olp.dto.*;
import com.olp.entity.User;
import com.olp.service.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CourseStructureControllerBatch63Test {
    @Test
    void getModuleReturnsServiceResponse() {
        CourseStructureService service = mock(CourseStructureService.class);
        CourseStructureController controller = new CourseStructureController(service);
        User user = mock(User.class);
        Authentication auth = new UsernamePasswordAuthenticationToken(user, null);
        CourseModuleResponse expected = new CourseModuleResponse(101, 10, "Module", "Description", 1, java.util.List.of(), java.time.LocalDateTime.now(), java.time.LocalDateTime.now());
        when(service.resolveUser(auth)).thenReturn(user);
        when(service.getModule(user, 10, 101)).thenReturn(expected);
        var response = controller.getModule(10, 101, auth);
        assertEquals(200, response.getStatusCode().value());
        assertSame(expected, response.getBody());
        verify(service).getModule(user, 10, 101);
    }
}
