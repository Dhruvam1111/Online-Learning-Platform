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

class InstructorGamificationServiceBatch83Test {

    private final InstructorGamificationService service = new InstructorGamificationService(null,null,null,null,null,null,null);
    @Test void absentLimitsFallBackToMinimum() {
        assertEquals(Integer.valueOf(2), ReflectionTestUtils.<Integer>invokeMethod(service,"validateWithinAdminLimit",null,null,2,10,"points"));
        assertEquals(Integer.valueOf(3), ReflectionTestUtils.<Integer>invokeMethod(service,"requireRange",null,null,3,10,"days"));
    }
    @Test void valuesAboveMaximumAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> ReflectionTestUtils.invokeMethod(service,"validateWithinAdminLimit",11,null,2,10,"points"));
        assertThrows(IllegalArgumentException.class, () -> ReflectionTestUtils.invokeMethod(service,"requireRange",11,null,2,10,"days"));
    }
    @Test void missingAdministratorIsRejected() {
        assertThrows(AccessDeniedException.class, () -> ReflectionTestUtils.invokeMethod(service,"requireAdmin",(Object)null));
    }
}
