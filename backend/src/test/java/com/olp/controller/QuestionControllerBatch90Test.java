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

class QuestionControllerBatch90Test {

    @Test void absentManualGradingBodyDelegatesWithoutRubricOverride() {
        QuestionService service=mock(QuestionService.class);
        QuestionController controller=new QuestionController(service);
        User user=new User(); var auth=new UsernamePasswordAuthenticationToken(user,null);
        when(service.resolveUser(auth)).thenReturn(user);
        assertEquals(HttpStatus.OK,controller.sendForManualGrading(5,null,auth).getStatusCode());
        verify(service).sendForManualGrading(user,5,null);
    }

}
