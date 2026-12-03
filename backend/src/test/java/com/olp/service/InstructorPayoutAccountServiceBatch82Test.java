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

class InstructorPayoutAccountServiceBatch82Test {
    private final InstructorPayoutAccountRepository accounts = mock(InstructorPayoutAccountRepository.class);
    private final InstructorPayoutAccountService service = new InstructorPayoutAccountService(accounts,null,null,null,null);
    @Test void lookupDelegatesForNonNullId() {
        when(accounts.findByInstructorId(42)).thenReturn(Optional.empty());
        assertTrue(service.findByInstructorId(42).isEmpty());
        verify(accounts).findByInstructorId(42);
    }
    @Test void absentInstructorIdentityDoesNotReadRepository() {
        assertTrue(service.findAndEnforceVerifiedAccountForPayout(null).isEmpty());
        User unsavedInstructor = new User();
        assertNull(unsavedInstructor.getId());
        assertTrue(service.findAndEnforceVerifiedAccountForPayout(unsavedInstructor).isEmpty());
        verifyNoInteractions(accounts);
    }
    @Test void normalizationHandlesBlankInputsAndShortUpiName() {
        assertNull(ReflectionTestUtils.invokeMethod(InstructorPayoutAccountService.class,"cleanText","  "));
        assertNull(ReflectionTestUtils.invokeMethod(InstructorPayoutAccountService.class,"cleanDigits"," - "));
        assertEquals("a•••@bank",ReflectionTestUtils.invokeMethod(InstructorPayoutAccountService.class,"maskUpiId","ab@bank"));
        assertEquals(Boolean.FALSE,ReflectionTestUtils.invokeMethod(InstructorPayoutAccountService.class,"namesMatchInstructor",null,"Test"));
        assertEquals(Boolean.FALSE,ReflectionTestUtils.invokeMethod(InstructorPayoutAccountService.class,"namesMatchInstructor","Test",null));
    }
}
