package com.olp.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.olp.dto.AdminCreateUserRequest;
import com.olp.dto.AdminDashboardStatsResponse;
import com.olp.dto.AdminRoleAssignRequest;
import com.olp.dto.AdminRoleAssignmentResponse;
import com.olp.dto.AdminUpdateUserRequest;
import com.olp.dto.AdminUserResponse;
import com.olp.dto.AssignCourseInstructorRequest;
import com.olp.dto.CourseInstructorResponse;
import com.olp.dto.InstructorPerformanceResponse;
import com.olp.entity.AdminPermission;
import com.olp.entity.AdminRoleAssignment;
import com.olp.entity.Course;
import com.olp.entity.CourseInstructor;
import com.olp.entity.CourseInstructorRole;
import com.olp.entity.CourseStatus;
import com.olp.entity.User;
import com.olp.exception.ResourceNotFoundException;
import com.olp.repository.AdminRoleAssignmentRepository;
import com.olp.repository.CertificateRepository;
import com.olp.repository.CourseInstructorRepository;
import com.olp.repository.CourseRepository;
import com.olp.repository.CourseSubmissionRepository;
import com.olp.repository.EnrollmentRepository;
import com.olp.repository.PaymentRepository;
import com.olp.repository.ReviewRepository;
import com.olp.repository.UserRepository;
import com.olp.security.JwtUtil;

@ExtendWith(MockitoExtension.class)
class AdminServiceBranchCoverageTest {

    @Mock private UserRepository userRepository;
    @Mock private CourseRepository courseRepository;
    @Mock private CourseSubmissionRepository courseSubmissionRepository;
    @Mock private EmailService emailService;
    @Mock private AdminAuditService adminAuditService;
    @Mock private EnrollmentRepository enrollmentRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private CertificateRepository certificateRepository;
    @Mock private ReviewRepository reviewRepository;
    @Mock private AdminRoleAssignmentRepository adminRoleAssignmentRepository;
    @Mock private CourseInstructorRepository courseInstructorRepository;
    @Mock private com.olp.security.UserSecurityIdentityCache userCache;
    @Mock private JwtUtil jwtUtil;
    @Mock private PasswordEncoder passwordEncoder;

    private AdminService service;
    private AdminService bareService;

    @BeforeEach
    void setUp() {
        service = new AdminService(userRepository, courseRepository, courseSubmissionRepository, emailService, adminAuditService);
        ReflectionTestUtils.setField(service, "enrollmentRepository", enrollmentRepository);
        ReflectionTestUtils.setField(service, "paymentRepository", paymentRepository);
        ReflectionTestUtils.setField(service, "certificateRepository", certificateRepository);
        ReflectionTestUtils.setField(service, "reviewRepository", reviewRepository);
        ReflectionTestUtils.setField(service, "adminRoleAssignmentRepository", adminRoleAssignmentRepository);
        ReflectionTestUtils.setField(service, "courseInstructorRepository", courseInstructorRepository);
        ReflectionTestUtils.setField(service, "userCache", userCache);
        ReflectionTestUtils.setField(service, "jwtUtil", jwtUtil);
        ReflectionTestUtils.setField(service, "passwordEncoder", passwordEncoder);

        bareService = new AdminService(userRepository, courseRepository, courseSubmissionRepository, null, null);
    }

    @Test
    void getDashboardStats_allBranches() {
        // Null/empty/malformed rows + non-BigDecimal revenue
        when(userRepository.countUsersByRole()).thenReturn(Arrays.asList(
                null,
                new Object[]{"STUDENT"},
                new Object[]{null, 5L},
                new Object[]{"STUDENT", 10L}
        ));
        when(courseRepository.countCoursesByStatus()).thenReturn(Arrays.asList(
                null,
                new Object[]{"PUBLISHED"},
                new Object[]{null, 2L},
                new Object[]{"PUBLISHED", 4L}
        ));
        when(enrollmentRepository.count()).thenReturn(25L);
        when(paymentRepository.summarizeSuccessfulPayments()).thenReturn(List.<Object[]>of(
                new Object[]{3L, 1500.50} // Double, not BigDecimal
        ));

        AdminDashboardStatsResponse stats = service.getDashboardStats();
        assertEquals(10L, stats.getTotalUsers());
        assertEquals(4L, stats.getActiveCourses());
        assertTrue(stats.isRevenueAvailable());
        assertEquals(new BigDecimal("1500.5"), stats.getTotalRevenue());

        // Null lists + successCount == 0 + bareService (null enrollmentRepository & paymentRepository)
        when(userRepository.countUsersByRole()).thenReturn(null);
        when(courseRepository.countCoursesByStatus()).thenReturn(null);
        AdminDashboardStatsResponse bareStats = bareService.getDashboardStats();
        assertEquals(0L, bareStats.getTotalUsers());
        assertFalse(bareStats.isRevenueAvailable());

        when(paymentRepository.summarizeSuccessfulPayments()).thenReturn(List.<Object[]>of(
                new Object[]{null, null}
        ));
        AdminDashboardStatsResponse zeroPay = service.getDashboardStats();
        assertFalse(zeroPay.isRevenueAvailable());

        when(paymentRepository.summarizeSuccessfulPayments()).thenReturn(Collections.emptyList());
        assertFalse(service.getDashboardStats().isRevenueAvailable());
    }

    @Test
    void getInstructorPerformance_allSortByAndNullBranches() {
        when(enrollmentRepository.countEnrollmentsByInstructor()).thenReturn(Arrays.asList(
                null,
                new Object[]{1},
                new Object[]{null, 5L},
                new Object[]{1, 10L}
        ));
        when(certificateRepository.countCertificatesByInstructor()).thenReturn(Arrays.asList(
                null,
                new Object[]{1},
                new Object[]{null, 2L},
                new Object[]{1, 5L}
        ));
        when(reviewRepository.summarizeRatingsByInstructor()).thenReturn(Arrays.asList(
                null,
                new Object[]{1, 4.5},
                new Object[]{null, 4.5, 2L},
                new Object[]{1, null, null},
                new Object[]{2, 4.8, 3L}
        ));
        when(courseRepository.summarizeCoursesByInstructor()).thenReturn(Arrays.asList(
                null,
                new Object[]{1, "Alice"},
                new Object[]{null, "NoId", "e", 1L, 1L},
                new Object[]{1, null, null, null, null},
                new Object[]{2, "Bob", "bob@olp.com", 3L, 2L}
        ));

        for (String sortBy : Arrays.asList(null, "instructorName", "totalCourses", "publishedCourses", "completionRate", "averageRating", "other")) {
            List<InstructorPerformanceResponse> asc = service.getInstructorPerformance(sortBy, "asc");
            assertEquals(2, asc.size());
            List<InstructorPerformanceResponse> desc = service.getInstructorPerformance(sortBy, "desc");
            assertEquals(2, desc.size());
        }

        // Null lists from repositories + bareService (null optional repos)
        when(enrollmentRepository.countEnrollmentsByInstructor()).thenReturn(null);
        when(certificateRepository.countCertificatesByInstructor()).thenReturn(null);
        when(reviewRepository.summarizeRatingsByInstructor()).thenReturn(null);
        when(courseRepository.summarizeCoursesByInstructor()).thenReturn(null);
        assertTrue(service.getInstructorPerformance("totalEnrollments", "desc").isEmpty());
        assertTrue(bareService.getInstructorPerformance("totalEnrollments", "asc").isEmpty());
    }

    @Test
    void adminRoleAssignments_allBranches() {
        assertTrue(bareService.getAdminRoleAssignments().isEmpty());
        assertThrows(IllegalStateException.class, () -> bareService.revokeAdminRole(1));

        AdminRoleAssignRequest nullReq = new AdminRoleAssignRequest();
        assertThrows(IllegalArgumentException.class, () -> service.assignAdminRole(null, null));
        assertThrows(IllegalArgumentException.class, () -> service.assignAdminRole(nullReq, null));

        nullReq.setUserId(1);
        assertThrows(IllegalStateException.class, () -> bareService.assignAdminRole(nullReq, null));

        User inactive = new User();
        inactive.setId(1);
        inactive.setAccountStatus("suspended");
        when(userRepository.findById(1)).thenReturn(Optional.of(inactive));
        assertThrows(IllegalArgumentException.class, () -> service.assignAdminRole(nullReq, null));

        User active = new User();
        active.setId(2);
        active.setName("Admin2");
        active.setEmail("a2@olp.com");
        active.setAccountStatus("active");
        active.setRole("student");
        when(userRepository.findById(2)).thenReturn(Optional.of(active));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        AdminRoleAssignRequest badRole = new AdminRoleAssignRequest();
        badRole.setUserId(2);
        badRole.setAdminRole(null);
        assertThrows(IllegalArgumentException.class, () -> service.assignAdminRole(badRole, null));

        // SUB_ADMIN with null/empty permissions
        badRole.setAdminRole("SUB_ADMIN");
        badRole.setPermissions(Collections.emptySet());
        assertThrows(IllegalArgumentException.class, () -> service.assignAdminRole(badRole, null));

        // SUPER_ADMIN with existing assignment and actingAdmin == null
        AdminRoleAssignRequest superReq = new AdminRoleAssignRequest();
        superReq.setUserId(2);
        superReq.setAdminRole("SUPER_ADMIN");
        AdminRoleAssignment existing = new AdminRoleAssignment(active, "SUB_ADMIN", "MANAGE_USERS", null);
        ReflectionTestUtils.setField(existing, "id", 10);
        when(adminRoleAssignmentRepository.findByUserId(2)).thenReturn(Optional.of(existing));
        when(adminRoleAssignmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        AdminRoleAssignmentResponse res = service.assignAdminRole(superReq, null);
        assertEquals("SUPER_ADMIN", res.getAdminRole());
        verify(userCache).invalidate(2);

        // SUB_ADMIN with valid permission and new assignment + actingAdmin
        User acting = new User();
        acting.setId(99);
        AdminRoleAssignRequest subReq = new AdminRoleAssignRequest();
        subReq.setUserId(2);
        subReq.setAdminRole("SUB_ADMIN");
        subReq.setPermissions(Set.of(AdminPermission.MANAGE_USERS.name()));
        when(adminRoleAssignmentRepository.findByUserId(2)).thenReturn(Optional.empty());
        AdminRoleAssignmentResponse subRes = service.assignAdminRole(subReq, acting);
        assertEquals("SUB_ADMIN", subRes.getAdminRole());

        // Revoke when user is null on assignment and permissions blank
        AdminRoleAssignment blankPerm = new AdminRoleAssignment(null, "ADMIN", "   ", null);
        when(adminRoleAssignmentRepository.findByUserId(2)).thenReturn(Optional.of(blankPerm));
        AdminRoleAssignmentResponse revRes = service.revokeAdminRole(2);
        assertFalse(revRes.isActive());
        assertTrue(revRes.getPermissions().isEmpty());
    }

    @Test
    void assignCourseInstructor_andUserLifecycleBranches() {
        assertThrows(IllegalArgumentException.class, () -> service.assignCourseInstructor(1, null));
        AssignCourseInstructorRequest emptyReq = new AssignCourseInstructorRequest();
        assertThrows(IllegalArgumentException.class, () -> service.assignCourseInstructor(1, emptyReq));

        User prevOwner = new User();
        prevOwner.setId(10);
        prevOwner.setName("Prev");
        prevOwner.setEmail("prev@olp.com");
        prevOwner.setRole("instructor");
        prevOwner.setAccountStatus("active");

        User newInst = new User();
        newInst.setId(20);
        newInst.setName("NewInst");
        newInst.setEmail("new@olp.com");
        newInst.setRole("instructor");
        newInst.setAccountStatus("active");

        Course course = new Course();
        course.setId(100);
        course.setTitle("Java");
        course.setInstructor(prevOwner);

        when(courseRepository.findById(100)).thenReturn(Optional.of(course));
        when(courseRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.findById(20)).thenReturn(Optional.of(newInst));

        // Blank role -> defaults to CO_INSTRUCTOR, already assigned throws
        AssignCourseInstructorRequest coReq = new AssignCourseInstructorRequest();
        coReq.setInstructorId(20);
        coReq.setRole("   ");
        when(courseInstructorRepository.existsByCourseIdAndInstructorId(100, 20)).thenReturn(true);
        assertThrows(IllegalStateException.class, () -> service.assignCourseInstructor(100, coReq));

        // OWNER reassignment with emailService throwing on previousOwner notification
        AssignCourseInstructorRequest ownerReq = new AssignCourseInstructorRequest();
        ownerReq.setInstructorId(20);
        ownerReq.setRole("OWNER");
        CourseInstructor prevMapping = new CourseInstructor(course, prevOwner, CourseInstructorRole.OWNER);
        when(courseInstructorRepository.findByCourseIdAndInstructorId(100, 10)).thenReturn(Optional.of(prevMapping));
        when(courseInstructorRepository.findByCourseIdAndInstructorId(100, 20)).thenReturn(Optional.empty());
        doThrow(new RuntimeException("smtp down")).when(emailService)
                .sendCourseInstructorChangeEmail(eq("prev@olp.com"), any(), any(), eq("REASSIGNED"), any());

        CourseInstructorResponse ownerRes = service.assignCourseInstructor(100, ownerReq);
        assertEquals(CourseInstructorRole.OWNER, ownerRes.getRole());

        // Same owner reassigned to self (previousOwner.getId().equals(newInstructor.getId()))
        course.setInstructor(newInst);
        when(courseInstructorRepository.findByCourseIdAndInstructorId(100, 20))
                .thenReturn(Optional.of(new CourseInstructor(course, newInst, CourseInstructorRole.OWNER)));
        service.assignCourseInstructor(100, ownerReq);

        // createUser with blank password (temp password generated) and emailService == null
        AdminCreateUserRequest createReq = new AdminCreateUserRequest();
        createReq.setName("New User");
        createReq.setEmail("u@olp.com");
        createReq.setRole("student");
        createReq.setPassword("   ");
        when(userRepository.existsByEmail("u@olp.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(50);
            return u;
        });
        AdminUserResponse created = bareService.createUser(createReq);
        assertEquals("u@olp.com", created.getEmail());

        // updateUser trying to modify admin/sub_admin or promote to sub_admin
        User subAdmin = new User();
        subAdmin.setId(60);
        subAdmin.setRole("sub_admin");
        subAdmin.setAccountStatus("active");
        when(userRepository.findById(60)).thenReturn(Optional.of(subAdmin));

        AdminUpdateUserRequest promoteSub = new AdminUpdateUserRequest();
        promoteSub.setRole("sub_admin");
        assertThrows(IllegalArgumentException.class, () -> service.updateUser(60, promoteSub));

        AdminUpdateUserRequest demoteSub = new AdminUpdateUserRequest();
        demoteSub.setRole("student");
        assertThrows(IllegalArgumentException.class, () -> service.updateUser(60, demoteSub));

        // triggerPasswordReset on suspended account & cleanBaseUrl with trailing slash
        subAdmin.setAccountStatus("suspended");
        assertThrows(IllegalArgumentException.class, () -> service.triggerPasswordReset(60));

        subAdmin.setAccountStatus("active");
        service.setPublicApiUrl("https://api.olp.com///");
        when(jwtUtil.generatePasswordResetToken(eq(60), anyLong())).thenReturn("tok");
        assertTrue(service.triggerPasswordReset(60).isSuccess());

        // getUsers with blank filters & asc sort
        Page<User> page = new PageImpl<>(List.of(subAdmin));
        when(userRepository.findUsersWithFilters(isNull(), isNull(), isNull(), any(Pageable.class))).thenReturn(page);
        assertEquals(1, service.getUsers("   ", "   ", "   ", 0, 10, "name", "asc").getTotalElements());

        // approveInstructor on already active instructor
        User instActive = new User();
        instActive.setId(70);
        instActive.setRole("instructor");
        instActive.setAccountStatus("active");
        when(userRepository.findById(70)).thenReturn(Optional.of(instActive));
        assertThrows(IllegalArgumentException.class, () -> service.approveInstructor(70));
    }

    @Test
    void deleteCourse_nullStatus() {
        Course c = new Course();
        c.setId(200);
        c.setTitle("Draft");
        c.setStatus((CourseStatus) null);
        when(courseRepository.findById(200)).thenReturn(Optional.of(c));
        service.deleteCourse(200);
        verify(courseRepository).delete(c);
    }
}
