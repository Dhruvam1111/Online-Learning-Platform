package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import com.olp.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.mock.web.MockMultipartFile;
import org.mockito.ArgumentCaptor;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class InstructorMediaServiceBatch116Test {

    @Test void firstPictureCreatesMissingProfileAndHistory(){
        UserRepository users=mock(UserRepository.class);InstructorProfileRepository profiles=mock(InstructorProfileRepository.class);InstructorUploadHistoryRepository history=mock(InstructorUploadHistoryRepository.class);FileStorageService storage=mock(FileStorageService.class);
        InstructorMediaService service=new InstructorMediaService(users,profiles,mock(InstructorCredentialRepository.class),history,storage);
        User instructor=new User();instructor.setId(9);instructor.setRole("instructor");MockMultipartFile file=new MockMultipartFile("file","avatar.png","image/png",new byte[]{1,2,3});
        when(users.findById(9)).thenReturn(Optional.of(instructor));when(profiles.findByInstructorId(9)).thenReturn(Optional.empty());when(storage.storeProfilePicture(9,file)).thenReturn("profile-pictures/avatar.png");
        ProfilePictureResponse response=service.uploadProfilePicture(instructor,file);
        assertEquals("/api/instructors/9/picture",response.getProfilePictureUrl());assertEquals("Profile picture uploaded successfully",response.getMessage());
        ArgumentCaptor<InstructorProfile> saved=ArgumentCaptor.forClass(InstructorProfile.class);verify(profiles).save(saved.capture());assertSame(instructor,saved.getValue().getInstructor());assertEquals("profile-pictures/avatar.png",saved.getValue().getProfilePictureUrl());assertNotNull(saved.getValue().getCreatedAt());verify(history).save(any(InstructorUploadHistory.class));verify(storage,never()).deleteFile(anyString());
    }

}
