package com.olp.service;

import com.olp.entity.*;
import com.olp.exception.*;
import com.olp.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InstructorMediaServiceBatch58Test {
    private final UserRepository users = mock(UserRepository.class);
    private final InstructorProfileRepository profiles = mock(InstructorProfileRepository.class);
    private final InstructorCredentialRepository credentials = mock(InstructorCredentialRepository.class);
    private final FileStorageService storage = mock(FileStorageService.class);
    private final InstructorMediaService service = new InstructorMediaService(users, profiles, credentials, mock(InstructorUploadHistoryRepository.class), storage);
    private User instructor(int id) {
        User u = new User("Teacher", "teacher@example.test", "hash", "instructor", "active");
        u.setId(id);
        return u;
    }
    @Test void nullPictureIdIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> service.getProfilePicture(null));
        verifyNoInteractions(profiles, storage);
    }
    @Test void nonexistentProfileCannotBeReadOrDeleted() {
        assertThrows(ResourceNotFoundException.class, () -> service.getProfilePicture(7));
        assertThrows(ResourceNotFoundException.class, () -> service.deleteProfilePicture(instructor(7)));
        verifyNoInteractions(storage);
    }
    @Test void noPictureToDeleteReturnsSuccess() {
        InstructorProfile profile = new InstructorProfile();
        profile.setProfilePictureUrl(" ");
        when(profiles.findByInstructorId(7)).thenReturn(Optional.of(profile));
        var response = service.deleteProfilePicture(instructor(7));
        assertTrue(response.isSuccess());
        assertEquals("No profile picture to delete", response.getMessage());
        verifyNoInteractions(storage);
    }
    @Test void missingUserCannotUploadPictureOrCredential() {
        assertThrows(InvalidCredentialsException.class, () -> service.uploadProfilePicture(instructor(7), null));
        assertThrows(InvalidCredentialsException.class, () -> service.uploadCredential(instructor(7), null, "CERTIFICATE"));
        verifyNoInteractions(storage);
    }
    @Test void missingCredentialCannotBeReadDownloadedOrDeleted() {
        User user = instructor(7);
        assertThrows(ResourceNotFoundException.class, () -> service.getCredential(user, 9));
        assertThrows(ResourceNotFoundException.class, () -> service.downloadCredential(user, 9));
        assertThrows(ResourceNotFoundException.class, () -> service.deleteCredential(user, 9));
        verifyNoInteractions(storage);
    }
    @Test void anotherInstructorsCredentialCannotBeDeleted() {
        InstructorCredential credential = new InstructorCredential();
        credential.setInstructor(instructor(8));
        when(credentials.findById(9)).thenReturn(Optional.of(credential));
        assertThrows(AccessDeniedException.class, () -> service.deleteCredential(instructor(7),9));
        verifyNoInteractions(storage);
    }
    @Test void adminCredentialListUsesActiveFilter() {
        when(credentials.findByInstructorIdAndStatus(7,"ACTIVE")).thenReturn(List.of());
        assertTrue(service.getCredentialsForAdmin(7).isEmpty());
        verify(credentials).findByInstructorIdAndStatus(7,"ACTIVE");
    }
}
