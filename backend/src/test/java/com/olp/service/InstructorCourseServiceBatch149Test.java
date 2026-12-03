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
class InstructorCourseServiceBatch149Test {

    final CourseRepository courses=mock(CourseRepository.class);final InstructorCourseService service=new InstructorCourseService(courses,mock(UserRepository.class));
    User owner(){User u=new User();u.setId(4);u.setRole("instructor");u.setAccountStatus("active");return u;}
    Course course(User u){Course c=new Course();c.setId(8);c.setInstructor(u);c.setStatus(CourseStatus.DRAFT);when(courses.findById(8)).thenReturn(Optional.of(c));return c;}
    @Test void threeArgumentDeleteRequiresConfirmation(){User u=owner();Course c=course(u);assertEquals("Course deletion must be confirmed with confirmation=true",assertThrows(IllegalArgumentException.class,()->service.deleteCourse(u,8,false)).getMessage());assertFalse(c.isDeleted());verify(courses,never()).save(any());}
    @Test void confirmedThreeArgumentDeleteSoftDeletesDraft(){User u=owner();Course c=course(u);when(courses.save(c)).thenReturn(c);service.deleteCourse(u,8,true);assertTrue(c.isDeleted());assertNotNull(c.getDeletedAt());verify(courses).save(c);}
    @Test void missingCourseIdIsRejected(){assertEquals("Course ID cannot be null",assertThrows(IllegalArgumentException.class,()->service.deleteCourse(owner(),null,true)).getMessage());verifyNoInteractions(courses);}

}
