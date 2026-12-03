package com.olp.service;

import com.olp.dto.AssignAdminRoleRequest;
import com.olp.entity.User;
import com.olp.entity.UserAdminPermission;
import com.olp.exception.ResourceNotFoundException;
import com.olp.repository.UserAdminPermissionRepository;
import com.olp.repository.UserRepository;
import com.olp.security.UserSecurityIdentityCache;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AdminRoleServiceCoverageTest {

    private final UserRepository userRepo = mock(UserRepository.class);
    private final UserAdminPermissionRepository permRepo = mock(UserAdminPermissionRepository.class);
    private final AdminAuditService auditSvc = mock(AdminAuditService.class);
    private final UserSecurityIdentityCache cache = mock(UserSecurityIdentityCache.class);
    private final TokenBlacklistService blacklist = mock(TokenBlacklistService.class);

    private AdminRoleService fullService() {
        return new AdminRoleService(userRepo, permRepo, auditSvc, cache, blacklist);
    }

    private AdminRoleService minimalService() {
        return new AdminRoleService(userRepo, permRepo, null, null, null);
    }

    @Test
    void listPermissionsUsersDetailsAndToResponseBranches() {
        AdminRoleService svc = fullService();
        assertFalse(svc.listAvailablePermissions().isEmpty());

        User admin = new User("Admin", "a@test.com", "h", "admin", "active");
        admin.setId(1);
        User sub = new User("Sub", "s@test.com", "h", "sub_admin", "active");
        sub.setId(2);
        User student = new User("Stu", "u@test.com", "h", "student", "active");
        student.setId(3);
        User deletedAdmin = new User("Del", "d@test.com", "h", "admin", "deleted");
        deletedAdmin.setId(4);
        deletedAdmin.setDeleted(true);

        when(userRepo.findAll()).thenReturn(List.of(admin, sub, student, deletedAdmin));
        when(permRepo.findByUserId(2)).thenReturn(List.of(new UserAdminPermission(sub, "MANAGE_FINANCE", admin)));
        assertEquals(2, svc.listAdminUsers().size());

        when(userRepo.findById(99)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> svc.getUserRoleDetails(99));

        when(userRepo.findById(4)).thenReturn(Optional.of(deletedAdmin));
        assertThrows(IllegalArgumentException.class, () -> svc.getUserRoleDetails(4));

        User statusDeleted = new User("Del2", "d2@test.com", "h", "student", "deleted");
        statusDeleted.setId(5);
        when(userRepo.findById(5)).thenReturn(Optional.of(statusDeleted));
        assertThrows(IllegalArgumentException.class, () -> svc.getUserRoleDetails(5));

        when(userRepo.findById(3)).thenReturn(Optional.of(student));
        assertTrue(svc.getUserRoleDetails(3).getPermissions().isEmpty());
    }

    @Test
    void assignAndRevokeCoverLastAdminAndMinimalBranches() {
        AdminRoleService min = minimalService();
        User actor = new User("Actor", "actor@test.com", "h", "admin", "active");
        actor.setId(1);
        User otherAdmin = new User("Other", "other@test.com", "h", "admin", "active");
        otherAdmin.setId(2);
        User target = new User("Target", "target@test.com", "h", "student", "active");
        target.setId(3);

        AssignAdminRoleRequest nullReq = null;
        assertThrows(IllegalArgumentException.class, () -> min.assignOrUpdateRole(actor, 3, nullReq));
        AssignAdminRoleRequest blankRole = new AssignAdminRoleRequest();
        blankRole.setRole("  ");
        assertThrows(IllegalArgumentException.class, () -> min.assignOrUpdateRole(actor, 3, blankRole));

        when(userRepo.findById(2)).thenReturn(Optional.of(otherAdmin));
        when(userRepo.findById(3)).thenReturn(Optional.of(target));
        when(userRepo.save(any())).thenAnswer(i -> i.getArgument(0));
        when(userRepo.findAll()).thenReturn(List.of(otherAdmin));

        // Cannot demote last active admin
        AssignAdminRoleRequest toSub = new AssignAdminRoleRequest();
        toSub.setRole("sub_admin");
        toSub.setPermissions(List.of("MANAGE_FINANCE"));
        assertThrows(IllegalArgumentException.class, () -> min.assignOrUpdateRole(actor, 2, toSub));
        assertThrows(IllegalArgumentException.class, () -> min.revokeAdminRole(actor, 2, "student"));

        // With another active admin present, demote and revoke succeed even with null optional services
        when(userRepo.findAll()).thenReturn(List.of(actor, otherAdmin));
        assertEquals("sub_admin", min.assignOrUpdateRole(actor, 2, toSub).getRole());
        assertEquals("student", min.revokeAdminRole(actor, 2, null).getRole());
    }
}
