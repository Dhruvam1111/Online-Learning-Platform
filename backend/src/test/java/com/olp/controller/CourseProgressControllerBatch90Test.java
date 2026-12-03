package com.olp.controller;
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

class CourseProgressControllerBatch90Test {

    @Test void unexpectedPrincipalCannotCompleteLecture() {
        CourseProgressService service=mock(CourseProgressService.class);
        CourseProgressController controller=new CourseProgressController(service);
        ResponseStatusException e=assertThrows(ResponseStatusException.class, () -> controller.completeLecture(1,2,new UsernamePasswordAuthenticationToken("not a user",null)));
        assertEquals(HttpStatus.UNAUTHORIZED,e.getStatusCode());
        verifyNoInteractions(service);
    }

}
