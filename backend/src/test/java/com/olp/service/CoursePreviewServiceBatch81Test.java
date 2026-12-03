package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.*;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CoursePreviewServiceBatch81Test {
    private final UserRepository users = mock(UserRepository.class);
    private final CoursePreviewService service = new CoursePreviewService(null,null,null,null,null,users);
    @Test void unknownEmailCannotResolveUser() {
        Authentication auth = new UsernamePasswordAuthenticationToken("missing@example.test", "");
        when(users.findByEmail("missing@example.test")).thenReturn(Optional.empty());
        assertThrows(InvalidCredentialsException.class, () -> service.resolveUser(auth));
    }
    @Test void nullPrincipalRejected() {
        assertThrows(InvalidCredentialsException.class, () -> service.resolveUser(mock(Authentication.class)));
    }
}
