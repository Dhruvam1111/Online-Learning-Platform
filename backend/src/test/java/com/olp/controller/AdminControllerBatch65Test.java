package com.olp.controller;
import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.service.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminControllerBatch65Test {
    private final AdminService admin = mock(AdminService.class);
    private final InstructorMediaService media = mock(InstructorMediaService.class);
    private final Authentication auth = mock(Authentication.class);

    @Test void credentialListDelegates() {
        var controller = new AdminController(admin, media);
        List<InstructorCredentialResponse> expected = List.of();
        when(media.getCredentialsForAdmin(12)).thenReturn(expected);
        assertSame(expected, controller.getInstructorCredentials(12).getBody());
        verify(media).getCredentialsForAdmin(12);
    }
    @Test void credentialsRequireMediaService() {
        var controller = new AdminController(admin);
        assertThrows(IllegalStateException.class, () -> controller.getInstructorCredentials(12));
    }
    @Test void associationEndpointsRequireAssociationService() {
        var controller = new AdminController(admin, media);
        assertAll(
            () -> assertThrows(IllegalStateException.class, () -> controller.getAssociationRequests(null, auth)),
            () -> assertThrows(IllegalStateException.class, () -> controller.approveAssociationRequest(1, null, auth)),
            () -> assertThrows(IllegalStateException.class, () -> controller.rejectAssociationRequest(1, null, auth)),
            () -> assertThrows(IllegalStateException.class, () -> controller.getCourseInstructors(1, auth))
        );
    }
}
