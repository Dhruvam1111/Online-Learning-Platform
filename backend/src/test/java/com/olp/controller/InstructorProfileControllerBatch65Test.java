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
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
class InstructorProfileControllerBatch65Test {
    private final InstructorProfileService profiles = mock(InstructorProfileService.class);
    private final InstructorMediaService media = mock(InstructorMediaService.class);
    private final Authentication auth = mock(Authentication.class);
    private final User user = new User("Teacher", "teacher@example.com", "hash", "instructor");
    private final InstructorProfileController controller = new InstructorProfileController(profiles, media);

    @Test void differentQueryIdsAreRejected() {
        user.setId(7);
        when(profiles.resolveUser(auth)).thenReturn(user);
        assertThrows(AccessDeniedException.class, () -> controller.getProfile(auth, 8, null, null));
        assertThrows(AccessDeniedException.class, () -> controller.getProfile(auth, 7, 8, null));
        assertThrows(AccessDeniedException.class, () -> controller.getProfile(auth, 7, 7, 8));
        assertEquals(200, controller.getProfile(auth, 7, 7, 7).getStatusCode().value());
        verify(profiles).getProfile(user);
    }
    @Test void pictureEndpointRequiresMedia() {
        var limited = new InstructorProfileController(profiles);
        assertThrows(IllegalStateException.class, () -> limited.getInstructorProfilePicture(7));
    }
    @Test void unknownPictureExtensionDefaultsToJpeg() {
        Resource resource = mock(Resource.class);
        when(resource.getFilename()).thenReturn("avatar.unknownextension123");
        when(media.getProfilePicture(7)).thenReturn(resource);
        var response = controller.getInstructorProfilePicture(7);
        assertEquals(MediaType.IMAGE_JPEG, response.getHeaders().getContentType());
        assertSame(resource, response.getBody());
    }
    @Test void credentialWithoutTypeDefaultsToOctetStream() {
        when(profiles.resolveUser(auth)).thenReturn(user);
        InstructorCredentialResponse metadata = mock(InstructorCredentialResponse.class);
        when(metadata.getOriginalFileName()).thenReturn("document.pdf");
        when(media.getCredential(user, 2)).thenReturn(metadata);
        Resource resource = mock(Resource.class);
        when(media.downloadCredential(user, 2)).thenReturn(resource);
        var response = controller.downloadCredential(auth, 2);
        assertEquals(MediaType.APPLICATION_OCTET_STREAM, response.getHeaders().getContentType());
        assertEquals("attachment; filename=\"document.pdf\"", response.getHeaders().getFirst("Content-Disposition"));
        assertSame(resource, response.getBody());
    }
}
