package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import com.olp.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.mock.web.MockMultipartFile;
import org.mockito.ArgumentCaptor;
import java.util.*;
import java.time.*;
import java.sql.ResultSet;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class AdminServiceBatch181Test {

    final UserRepository users=mock(UserRepository.class); final CourseRepository courses=mock(CourseRepository.class); final AdminAuditService audit=mock(AdminAuditService.class); final com.olp.security.UserSecurityIdentityCache cache=mock(com.olp.security.UserSecurityIdentityCache.class);
    final AdminService service=new AdminService(users,courses,null,null,audit);
    User setup(String role,String status){User u=new User();u.setId(81);u.setName("Test user");u.setEmail("user@example.test");u.setRole(role);u.setAccountStatus(status);when(users.findById(81)).thenReturn(Optional.of(u));when(users.save(u)).thenReturn(u);org.springframework.test.util.ReflectionTestUtils.setField(service,"userCache",cache);return u;}
    @Test void approvalInvalidatesCache(){User u=setup("instructor","pending");assertEquals("active",service.approveInstructor(81).getAccountStatus());verify(cache).invalidate(81);verify(users).save(u);}
    @Test void rejectionInvalidatesCache(){User u=setup("instructor","pending");assertEquals("rejected",service.rejectInstructor(81).getAccountStatus());verify(cache).invalidate(81);verify(users).save(u);}
    @Test void suspensionInvalidatesCache(){User u=setup("student","active");assertEquals("suspended",service.suspendUser(81).getAccountStatus());verify(cache).invalidate(81);verify(users).save(u);}
    @Test void activationInvalidatesCache(){User u=setup("student","suspended");assertEquals("active",service.activateUser(81).getAccountStatus());verify(cache).invalidate(81);verify(users).save(u);}
    @Test void deletionInvalidatesCacheAndRecordsAudit(){User u=setup("student","active");service.deleteUser(81);verify(users).save(u);verify(cache).invalidate(81);verify(audit).recordLog("USER_DELETED","USER","81","Test user","Soft-deleted and anonymized user: Test user (user@example.test, role: student)","active","deleted");}
    @Test void archiveRecordsStatusTransition(){Course c=new Course();c.setId(82);c.setTitle("Networks");c.setStatus(CourseStatus.PUBLISHED);when(courses.findById(82)).thenReturn(Optional.of(c));when(courses.save(c)).thenReturn(c);assertEquals("archived",service.archiveCourse(82).getStatus());verify(audit).recordLog("COURSE_ARCHIVED","COURSE","82","Networks","Archived course (data and enrollments retained)","PUBLISHED","ARCHIVED");}

}
