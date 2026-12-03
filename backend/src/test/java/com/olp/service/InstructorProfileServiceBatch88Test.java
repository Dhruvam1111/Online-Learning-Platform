package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import com.olp.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InstructorProfileServiceBatch88Test {

    private final UserRepository users=mock(UserRepository.class);
    private final InstructorProfileService service=new InstructorProfileService(users,null);
    @Test void emailPrincipalResolvesThroughRepository() {
        User user=new User(); user.setId(4);
        when(users.findByEmail("i@example.test")).thenReturn(Optional.of(user));
        assertSame(user,service.resolveUser(new UsernamePasswordAuthenticationToken("i@example.test",null)));
    }
    @Test void nullUpdateBodyAndSummaryIdAreRejected() {
        User user=new User(); user.setRole("instructor");
        assertThrows(IllegalArgumentException.class, () -> service.updateProfile(user,null));
        assertThrows(IllegalArgumentException.class, () -> service.getInstructorSummary(null));
        verifyNoInteractions(users);
    }
    @Test void foreignIdsCannotUpdateProfile() {
        User user=new User(); user.setId(4); user.setRole("instructor");
        UpdateInstructorProfileRequest request=new UpdateInstructorProfileRequest(); request.setId(5);
        assertThrows(AccessDeniedException.class, () -> service.updateProfile(user,request));
        request.setId(4); request.setUserId(5);
        assertThrows(AccessDeniedException.class, () -> service.updateProfile(user,request));
        verifyNoInteractions(users);
    }

}
