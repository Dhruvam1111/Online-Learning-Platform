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

class CourseAuditServiceBatch79Test {
    @Test void unserializableAuditValueFallsBackToText() {
        CourseAuditRepository repo = mock(CourseAuditRepository.class);
        when(repo.save(any(CourseAudit.class))).thenAnswer(i -> i.getArgument(0));
        CourseAuditService service = new CourseAuditService(repo, mock(CourseRepository.class));
        Map<String,Object> values = Map.of("value", new Object());
        CourseAudit result = service.recordAudit(mock(Course.class), mock(User.class), "UPDATE", "value", values, Map.of());
        assertEquals(values.toString(), result.getPreviousValues());
        assertEquals("{}", result.getNewValues());
    }
}
