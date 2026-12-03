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
class AdminServiceBatch172Test {

    final UserRepository users=mock(UserRepository.class);final CourseRepository courses=mock(CourseRepository.class);final AdminService service=new AdminService(users,courses);
    @Test void resetWithoutJwtConfigurationFailsExplicitly(){User u=new User();u.setId(31);u.setAccountStatus("active");when(users.findById(31)).thenReturn(Optional.of(u));assertEquals("JwtUtil is not configured",assertThrows(IllegalStateException.class,()->service.triggerPasswordReset(31)).getMessage());verify(users,never()).save(any());}
    @Test void absentInstructorAssignmentRequestCannotReadCourse(){assertEquals("Instructor ID is required",assertThrows(IllegalArgumentException.class,()->service.assignCourseInstructor(32,null)).getMessage());verifyNoInteractions(courses,users);}

}
