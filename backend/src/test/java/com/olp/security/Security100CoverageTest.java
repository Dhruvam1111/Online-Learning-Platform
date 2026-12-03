package com.olp.security;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.olp.entity.AdminRoleAssignment;
import com.olp.entity.User;
import com.olp.entity.UserAdminPermission;
import com.olp.repository.AdminRoleAssignmentRepository;
import com.olp.repository.UserAdminPermissionRepository;
import com.olp.repository.UserRepository;
import com.olp.service.TokenBlacklistService;

class Security100CoverageTest {

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void rbacService_subAdminAndPermissionBranches() {
        RbacService rbac = new RbacService();

        assertFalse(rbac.hasPermission(null));
        assertFalse(rbac.hasPermission("   "));

        // Full admin -> true for any permission
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("a", null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
        assertTrue(rbac.isAdminOrSubAdmin());
        assertTrue(rbac.hasPermission("MANAGE_USERS"));

        // Non-admin, non-sub-admin -> false
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("s", null, List.of(new SimpleGrantedAuthority("ROLE_STUDENT"))));
        assertFalse(rbac.isSubAdmin());
        assertFalse(rbac.isAdminOrSubAdmin());
        assertFalse(rbac.hasPermission("MANAGE_USERS"));

        // Sub-admin with matching and non-matching permission
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("sa", null, List.of(
                        new SimpleGrantedAuthority("ROLE_SUB_ADMIN"),
                        new SimpleGrantedAuthority("PERM_MANAGE_USERS"))));
        assertTrue(rbac.isSubAdmin());
        assertTrue(rbac.isAdminOrSubAdmin());
        assertTrue(rbac.hasPermission("manage_users"));
        assertFalse(rbac.hasPermission("MANAGE_FINANCE"));

        // Sub-admin where auth.getAuthorities() is null on second call (auth == null / getAuthorities == null)
        Authentication customAuth = mock(Authentication.class);
        when(customAuth.isAuthenticated()).thenReturn(true);
        Collection<GrantedAuthority> subAdminAuths = List.of(new SimpleGrantedAuthority("ROLE_SUB_ADMIN"));
        when(customAuth.getAuthorities())
                .thenReturn((Collection) subAdminAuths) // isAdmin() -> false
                .thenReturn((Collection) subAdminAuths) // isSubAdmin() -> true
                .thenReturn(null);                      // hasPermission() -> null authorities
        SecurityContextHolder.getContext().setAuthentication(customAuth);
        assertFalse(rbac.hasPermission("MANAGE_USERS"));
    }

    @Test
    void authRateFilter_redisFallbackAndWindowEvictionBranches() throws Exception {
        // 1. Redis throws -> falls back to in-memory counter
        StringRedisTemplate failingRedis = mock(StringRedisTemplate.class);
        when(failingRedis.execute(any(RedisScript.class), anyList())).thenThrow(new RuntimeException("redis down"));
        AuthRateFilter filterWithRedis = new AuthRateFilter(failingRedis);

        MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/auth/otp/send");
        req.setRemoteAddr("10.0.0.1");
        MockHttpServletResponse res = new MockHttpServletResponse();
        filterWithRedis.doFilterInternal(req, res, new MockFilterChain());
        assertEquals(200, res.getStatus());

        // Second call hits existing window (now - windowStartMs < WINDOW_MS)
        filterWithRedis.doFilterInternal(req, new MockHttpServletResponse(), new MockFilterChain());

        // 2. redis == null, > 10_000 entries in localCounters, and expired window replacement
        AuthRateFilter localFilter = new AuthRateFilter(null);
        @SuppressWarnings("unchecked")
        ConcurrentHashMap<String, Object> counters = (ConcurrentHashMap<String, Object>) ReflectionTestUtils.getField(localFilter, "localCounters");
        Class<?> wcClass = Class.forName("com.olp.security.AuthRateFilter$WindowCounter");
        var ctor = wcClass.getDeclaredConstructor(long.class);
        ctor.setAccessible(true);

        long expiredTs = System.currentTimeMillis() - 120_000L;
        long freshTs = System.currentTimeMillis();
        for (int i = 0; i < 10_000; i++) {
            counters.put("old-" + i, ctor.newInstance(expiredTs));
        }
        counters.put("active-keep", ctor.newInstance(freshTs));
        counters.put("10.0.0.2", ctor.newInstance(expiredTs));

        MockHttpServletRequest req2 = new MockHttpServletRequest("POST", "/api/auth/otp/send");
        req2.setRemoteAddr("10.0.0.2");
        localFilter.doFilterInternal(req2, new MockHttpServletResponse(), new MockFilterChain());
        assertTrue(counters.containsKey("active-keep"));
        assertFalse(counters.containsKey("old-0"));
    }

    @Test
    void jwtAuthenticationFilter_remainingBranches() throws Exception {
        JwtUtil jwtUtil = mock(JwtUtil.class);
        UserRepository userRepository = mock(UserRepository.class);
        TokenBlacklistService blacklist = mock(TokenBlacklistService.class);
        UserAdminPermissionRepository permRepo = mock(UserAdminPermissionRepository.class);
        AdminRoleAssignmentRepository roleRepo = mock(AdminRoleAssignmentRepository.class);

        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(
                jwtUtil, userRepository, new ObjectMapper().findAndRegisterModules(), blacklist);
        ReflectionTestUtils.setField(filter, "userCache", null);
        ReflectionTestUtils.setField(filter, "userAdminPermissionRepository", permRepo);
        ReflectionTestUtils.setField(filter, "adminRoleAssignmentRepository", roleRepo);

        when(jwtUtil.validateToken("tok")).thenReturn(true);
        when(jwtUtil.getUserIdFromToken("tok")).thenReturn(1);
        when(jwtUtil.getRoleFromToken("tok")).thenReturn("sub_admin");
        when(jwtUtil.getPurposeFromToken("tok")).thenReturn("ACCESS");
        when(jwtUtil.getIssuedAtFromToken("tok")).thenReturn(new Date());
        when(blacklist.isUserTokenRevoked(eq(1), any())).thenReturn(false);

        // 1. Deleted account via isDeleted()=true (status="active")
        User deletedFlagUser = new User();
        deletedFlagUser.setId(1);
        deletedFlagUser.setAccountStatus("active");
        deletedFlagUser.setDeleted(true);
        when(userRepository.findById(1)).thenReturn(Optional.of(deletedFlagUser));

        MockHttpServletRequest req = new MockHttpServletRequest();
        req.addHeader("Authorization", "Bearer tok");
        MockHttpServletResponse res1 = new MockHttpServletResponse();
        filter.doFilterInternal(req, res1, new MockFilterChain());
        assertEquals(403, res1.getStatus());

        // 2. Deleted account via status="deleted" (isDeleted()=false)
        User deletedStatusUser = new User();
        deletedStatusUser.setId(1);
        deletedStatusUser.setAccountStatus("deleted");
        deletedStatusUser.setDeleted(false);
        when(userRepository.findById(1)).thenReturn(Optional.of(deletedStatusUser));
        MockHttpServletResponse res2 = new MockHttpServletResponse();
        filter.doFilterInternal(req, res2, new MockFilterChain());
        assertEquals(403, res2.getStatus());

        // 3. sub_admin with blank user.getRole() -> falls back to JWT role "sub_admin",
        //    userAdminPermissionRepository returns a permission, assignment has ",MANAGE_USERS,"
        User subAdmin = new User();
        subAdmin.setId(1);
        subAdmin.setAccountStatus("active");
        subAdmin.setRole("   ");
        when(userRepository.findById(1)).thenReturn(Optional.of(subAdmin));
        UserAdminPermission uap = mock(UserAdminPermission.class);
        when(uap.getPermission()).thenReturn("VIEW_AUDIT");
        when(permRepo.findByUserId(1)).thenReturn(List.of(uap));

        AdminRoleAssignment assignment = new AdminRoleAssignment(subAdmin, "SUB_ADMIN", ",MANAGE_USERS,", null);
        assignment.setActive(true);
        when(roleRepo.findByUserId(1)).thenReturn(Optional.of(assignment));

        filter.doFilterInternal(req, new MockHttpServletResponse(), new MockFilterChain());
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(auth);
        assertTrue(auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("PERM_VIEW_AUDIT")));
        assertTrue(auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("PERM_MANAGE_USERS")));

        // 4. user.getRole() == null and assignment with null & blank permissions
        subAdmin.setRole(null);
        assignment.setPermissions(null);
        filter.doFilterInternal(req, new MockHttpServletResponse(), new MockFilterChain());

        assignment.setPermissions("   ");
        filter.doFilterInternal(req, new MockHttpServletResponse(), new MockFilterChain());

        // 5. adminRoleAssignmentRepository == null
        ReflectionTestUtils.setField(filter, "adminRoleAssignmentRepository", null);
        subAdmin.setRole("admin");
        filter.doFilterInternal(req, new MockHttpServletResponse(), new MockFilterChain());
    }
}
