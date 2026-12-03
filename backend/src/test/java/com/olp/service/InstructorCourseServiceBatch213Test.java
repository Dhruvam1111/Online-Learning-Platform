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
class InstructorCourseServiceBatch213Test {

    @Test void deletedCourseCannotBeArchivedOrDeletedAgain(){CourseRepository courses=mock(CourseRepository.class);var service=new InstructorCourseService(courses,mock(UserRepository.class),null,null,null,null,null);User owner=new User();owner.setId(212);owner.setRole("instructor");owner.setAccountStatus("active");Course c=new Course(owner,"Networks",null,"General",CourseStatus.DRAFT);c.setId(213);c.setDeleted(true);when(courses.findById(213)).thenReturn(Optional.of(c));assertThrows(ResourceNotFoundException.class,()->service.archiveCourse(owner,213));assertThrows(ResourceNotFoundException.class,()->service.deleteCourse(owner,213));verify(courses,never()).save(any());}

}
