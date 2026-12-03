package com.olp.service;

import com.olp.entity.*;
import com.olp.repository.*;
import org.junit.jupiter.api.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class AdminAuditServiceBatch42Test {
    private final AdminAuditLogRepository logs = mock(AdminAuditLogRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final AdminAuditService service = new AdminAuditService(logs, users);
    @BeforeEach void clearBefore() { SecurityContextHolder.clearContext(); }
    @AfterEach void clearAfter() { SecurityContextHolder.clearContext(); }
    @Test void missingActorDoesNotWriteAudit() {
        when(users.findAll()).thenReturn(List.of());
        assertNull(service.recordLog(null,"action",null,null,null,null,null,null,null)); verifyNoInteractions(logs);
    }
    @Test void nullActionTypeAndTargetUseDefaults() {
        User admin = new User(); admin.setEmail("admin@example.com"); admin.setRole("admin");
        when(logs.save(any(AdminAuditLog.class))).thenAnswer(i -> i.getArgument(0));
        var log = service.recordLog(admin,null,null,null,null,null,null,null,null);
        assertEquals("UNKNOWN",log.getAction()); assertEquals("GENERAL",log.getTargetType()); assertEquals("",log.getTargetId()); assertSame(admin,log.getActor());
    }
    @Test void resolvesAuthenticatedEmailAndRejectsBlankName() {
        User admin = new User(); when(users.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("admin@example.com",null,List.of()));
        assertEquals(Optional.of(admin),service.resolveCurrentAdminUser());
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("   ",null,List.of()));
        assertTrue(service.resolveCurrentAdminUser().isEmpty());
    }
    @Test void unauthenticatedPrincipalIsIgnored() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("admin@example.com",null));
        assertTrue(service.resolveCurrentAdminUser().isEmpty()); verifyNoInteractions(users);
    }
    @Test void blankFiltersUseDefaultDescendingSort() {
        var pageable = org.springframework.data.domain.PageRequest.of(0,10,org.springframework.data.domain.Sort.by("createdAt").descending());
        when(logs.findWithFilters(null,null,null,null,null,null,pageable)).thenReturn(org.springframework.data.domain.Page.empty(pageable));
        assertNotNull(service.getAuditLogs(null,"  ",null,null,null,"  ",0,10,"  ",null));
        verify(logs).findWithFilters(null,null,null,null,null,null,pageable);
    }

}
