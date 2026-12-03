package com.olp.service;


import com.olp.exception.InvalidCredentialsException;
import com.olp.exception.ResourceNotFoundException;
import com.olp.dto.AdminCreateUserRequest;


import com.olp.dto.AdminDashboardStatsResponse;
import com.olp.dto.InstructorPerformanceResponse;
import com.olp.repository.CertificateRepository;
import com.olp.repository.ReviewRepository;
import com.olp.repository.EnrollmentRepository;
import com.olp.repository.PaymentRepository;
import java.math.BigDecimal;
import com.olp.dto.AssignCourseInstructorRequest;
import com.olp.dto.CourseInstructorResponse;
import com.olp.entity.CourseInstructor;
import com.olp.entity.CourseInstructorRole;
import com.olp.repository.CourseInstructorRepository;
import org.springframework.test.util.ReflectionTestUtils;
import com.olp.dto.ApiResponse; 
import com.olp.security.JwtUtil;
import com.olp.exception.DuplicateEmailException;
import com.olp.dto.AdminUpdateUserRequest;
import com.olp.dto.AdminCourseResponse;
import com.olp.dto.AdminUserResponse;
import com.olp.dto.CourseReviewRequest;
import com.olp.dto.PageResponse;
import com.olp.dto.RejectCourseRequest;
import com.olp.entity.Course;
import com.olp.entity.CourseStatus;
import com.olp.entity.CourseSubmission;
import com.olp.entity.User;
import com.olp.repository.CourseRepository;
import com.olp.repository.CourseSubmissionRepository;
import com.olp.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminServiceBatch71Test {

    @Mock
    private UserRepository userRepository;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private CourseSubmissionRepository courseSubmissionRepository;

    @Mock
    private EmailService emailService;
    @Mock
    private JwtUtil jwtUtil;
    @Mock private CourseInstructorRepository courseInstructorRepository;
    @Mock private EnrollmentRepository enrollmentRepository; 
    @Mock private PaymentRepository paymentRepository;
    @Mock
private CertificateRepository certificateRepository;

@Mock
private ReviewRepository reviewRepository;
    @InjectMocks
    private AdminService adminService;

    private User sampleStudent;
    private User pendingInstructor;
    private User adminUser;
    private Course sampleCourse;

    @BeforeEach
    void setUp() {
        sampleStudent = new User("Alice", "alice@student.com", "hash", "student", "active");
        sampleStudent.setId(1);

        pendingInstructor = new User("Dr. Chen", "chen@instructor.com", "hash", "instructor", "pending");
        pendingInstructor.setId(2);

        adminUser = new User("Admin", "admin@olp.com", "hash", "admin", "active");
        adminUser.setId(3);

        sampleCourse = new Course(pendingInstructor, "Java 101", "Basics of Java", "pending_review");
        sampleCourse.setId(10);
        ReflectionTestUtils.setField(adminService, "jwtUtil", jwtUtil);
        ReflectionTestUtils.setField(adminService, "courseInstructorRepository", courseInstructorRepository);    
        ReflectionTestUtils.setField(adminService, "enrollmentRepository", enrollmentRepository);
        ReflectionTestUtils.setField(adminService, "paymentRepository", paymentRepository);
        ReflectionTestUtils.setField(adminService, "certificateRepository", certificateRepository);
ReflectionTestUtils.setField(adminService, "reviewRepository", reviewRepository);
    }
@Test void rejectsNullUserUpdate() {
    assertThrows(IllegalArgumentException.class, () -> adminService.updateUser(1, null));
    verifyNoInteractions(userRepository);
}
@Test void rejectsBlankNameAndEmail() {
    when(userRepository.findById(1)).thenReturn(Optional.of(sampleStudent));
    assertThrows(IllegalArgumentException.class, () -> adminService.updateUser(1, new AdminUpdateUserRequest("  ", null, null)));
    assertThrows(IllegalArgumentException.class, () -> adminService.updateUser(1, new AdminUpdateUserRequest(null, "  ", null)));
    verify(userRepository, never()).save(any());
}
@Test void rejectsUnsupportedRoleAndAdminRoleChange() {
    when(userRepository.findById(1)).thenReturn(Optional.of(sampleStudent));
    when(userRepository.findById(3)).thenReturn(Optional.of(adminUser));
    assertThrows(IllegalArgumentException.class, () -> adminService.updateUser(1, new AdminUpdateUserRequest(null,null,"visitor")));
    assertThrows(IllegalArgumentException.class, () -> adminService.updateUser(3, new AdminUpdateUserRequest(null,null,"student")));
    verify(userRepository, never()).save(any());
}
@Test void successfulUserUpdateInvalidatesCacheAndAudits() {
    var cache = mock(com.olp.security.UserSecurityIdentityCache.class);
    var audit = mock(AdminAuditService.class);
    ReflectionTestUtils.setField(adminService,"userCache",cache);
    ReflectionTestUtils.setField(adminService,"adminAuditService",audit);
    when(userRepository.findById(1)).thenReturn(Optional.of(sampleStudent));
    when(userRepository.save(sampleStudent)).thenReturn(sampleStudent);
    var result = adminService.updateUser(1,new AdminUpdateUserRequest(" Alice Updated ",null,null));
    assertEquals("Alice Updated",result.getName());
    verify(cache).invalidate(1);
    verify(audit).recordLog(eq("USER_UPDATED"),eq("USER"),eq("1"),eq("Alice Updated"),eq("Updated user details"),contains("Alice"),contains("Alice Updated"));
}
@Test void studentCannotBeRejectedAsInstructor() {
    when(userRepository.findById(1)).thenReturn(Optional.of(sampleStudent));
    assertThrows(IllegalArgumentException.class, () -> adminService.rejectInstructor(1));
    verify(userRepository,never()).save(any());
}
}
