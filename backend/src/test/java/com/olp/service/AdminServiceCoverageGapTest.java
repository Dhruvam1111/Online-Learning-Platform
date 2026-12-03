package com.olp.service;

import com.olp.dto.AdminRoleAssignRequest;
import com.olp.entity.AdminRoleAssignment;
import com.olp.entity.User;
import com.olp.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AdminServiceCoverageGapTest {

    @Test
    void adminRoleAssignmentMethodsCoverAllBranches() {
        UserRepository userRepo = mock(UserRepository.class);
        CourseRepository courseRepo = mock(CourseRepository.class);
        AdminAuditService auditSvc = mock(AdminAuditService.class);
        AdminRoleAssignmentRepository roleRepo = mock(AdminRoleAssignmentRepository.class);

        AdminService svcNoRepo = new AdminService(userRepo, courseRepo, null, null, auditSvc);
        assertTrue(svcNoRepo.getAdminRoleAssignments().isEmpty());
        AdminRoleAssignRequest req = new AdminRoleAssignRequest();
        req.setUserId(1);
        assertThrows(IllegalStateException.class, () -> svcNoRepo.assignAdminRole(req, null));
        assertThrows(IllegalArgumentException.class, () -> svcNoRepo.assignAdminRole(null, null));

        AdminService svc = new AdminService(userRepo, courseRepo, null, null, auditSvc);
        ReflectionTestUtils.setField(svc, "adminRoleAssignmentRepository", roleRepo);

        User target = new User("Target", "t@test.com", "h", "student", "suspended");
        target.setId(5);
        req.setUserId(5);
        when(userRepo.findById(5)).thenReturn(Optional.of(target));
        assertThrows(IllegalArgumentException.class, () -> svc.assignAdminRole(req, null));

        target.setAccountStatus("active");
        req.setAdminRole("INVALID");
        assertThrows(IllegalArgumentException.class, () -> svc.assignAdminRole(req, null));

        req.setAdminRole("SUB_ADMIN");
        req.setPermissions(java.util.Set.of());
        assertThrows(IllegalArgumentException.class, () -> svc.assignAdminRole(req, null));

        req.setPermissions(java.util.Set.of(com.olp.entity.AdminPermission.values()[0].name()));
        when(roleRepo.findByUserId(5)).thenReturn(Optional.empty());
        when(roleRepo.save(any())).thenAnswer(i -> i.getArgument(0));
        when(userRepo.save(any())).thenAnswer(i -> i.getArgument(0));
        assertNotNull(svc.assignAdminRole(req, target));

        req.setAdminRole("SUPER_ADMIN");
        assertNotNull(svc.assignAdminRole(req, target));

        AdminRoleAssignment aWithNullUser = new AdminRoleAssignment();
        aWithNullUser.setPermissions("COURSE_APPROVAL, , USER_MANAGEMENT");
        AdminRoleAssignment aBlankPerms = new AdminRoleAssignment();
        aBlankPerms.setUser(target);
        aBlankPerms.setPermissions(" ");
        when(roleRepo.findAllWithUser()).thenReturn(List.of(aWithNullUser, aBlankPerms));
        assertEquals(2, svc.getAdminRoleAssignments().size());
    }
}
