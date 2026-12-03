package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InstructorMediaServiceBatch85Test {

    private final InstructorCredentialRepository credentials=mock(InstructorCredentialRepository.class);
    private final InstructorMediaService service=new InstructorMediaService(null,null,credentials,null,null);
    private User instructor(Integer id){User u=mock(User.class);when(u.getId()).thenReturn(id);when(u.getRole()).thenReturn("instructor");return u;}
    @Test void missingIdentityCannotListCredentials(){assertThrows(InvalidCredentialsException.class,()->service.getCredentials(null));assertThrows(InvalidCredentialsException.class,()->service.getCredentials(instructor(null)));verifyNoInteractions(credentials);}
    @Test void missingCredentialCannotBeReplaced(){when(credentials.findById(3)).thenReturn(Optional.empty());assertThrows(ResourceNotFoundException.class,()->service.replaceCredential(instructor(1),3,null,null));}
    @Test void otherInstructorCannotReplaceCredential(){InstructorCredential c=mock(InstructorCredential.class);User owner=instructor(2);when(c.getInstructor()).thenReturn(owner);when(credentials.findById(3)).thenReturn(Optional.of(c));assertThrows(AccessDeniedException.class,()->service.replaceCredential(instructor(1),3,null,null));}
    @Test void credentialWithoutOwnerIsNotVisibleToOrdinaryInstructor(){InstructorCredential c=mock(InstructorCredential.class);when(credentials.findById(3)).thenReturn(Optional.of(c));assertThrows(AccessDeniedException.class,()->service.getCredential(instructor(1),3));}
    @Test void unauthenticatedCredentialAccessIsRejected(){InstructorCredential c=mock(InstructorCredential.class);when(credentials.findById(3)).thenReturn(Optional.of(c));assertThrows(InvalidCredentialsException.class,()->service.getCredential(null,3));}
}
