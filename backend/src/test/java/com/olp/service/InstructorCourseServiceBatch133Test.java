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
class InstructorCourseServiceBatch133Test {

    final CourseRepository courses=mock(CourseRepository.class);
    final CourseInstructorRepository instructors=mock(CourseInstructorRepository.class);
    final InstructorCourseService service=new InstructorCourseService(courses,mock(UserRepository.class),instructors,null);
    User instructor(int id){User u=new User();u.setId(id);u.setRole("instructor");u.setAccountStatus("active");return u;}
    @Test void removingCoInstructorPreservesOwnerAndOtherMappings(){User owner=instructor(1),target=instructor(2),other=instructor(3);Course c=new Course();c.setId(5);c.setInstructor(owner);CourseInstructor a=new CourseInstructor(c,owner,CourseInstructorRole.OWNER),b=new CourseInstructor(c,target,CourseInstructorRole.CO_INSTRUCTOR),d=new CourseInstructor(c,other,CourseInstructorRole.CO_INSTRUCTOR),e=new CourseInstructor(c,null,CourseInstructorRole.CO_INSTRUCTOR);c.setInstructors(new ArrayList<>(List.of(a,b,d,e)));when(courses.findById(5)).thenReturn(Optional.of(c));when(instructors.findByCourseIdAndInstructorId(5,2)).thenReturn(Optional.of(b));service.removeCourseInstructor(owner,5,2);assertEquals(List.of(a,d,e),c.getInstructors());verify(instructors).delete(b);}
    @Test void threeArgumentDeletionRejectsUnconfirmedRequest(){User owner=instructor(1);Course c=new Course();c.setId(5);c.setInstructor(owner);c.setStatus(CourseStatus.DRAFT);when(courses.findById(5)).thenReturn(Optional.of(c));assertEquals("Course deletion must be confirmed with confirmation=true",assertThrows(IllegalArgumentException.class,()->service.deleteCourse(owner,5,false)).getMessage());assertFalse(c.isDeleted());verify(courses,never()).save(any());}

}
