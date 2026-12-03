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
class AdminServiceBatch124Test {

    @Test void reassignmentDemotesFormerOwner(){UserRepository users=mock(UserRepository.class);CourseRepository courses=mock(CourseRepository.class);CourseInstructorRepository mappings=mock(CourseInstructorRepository.class);AdminService service=new AdminService(users,courses);org.springframework.test.util.ReflectionTestUtils.setField(service,"courseInstructorRepository",mappings);User oldOwner=new User();oldOwner.setId(1);oldOwner.setRole("instructor");User next=new User();next.setId(2);next.setRole("instructor");next.setAccountStatus("active");Course course=new Course();course.setId(3);course.setInstructor(oldOwner);CourseInstructor oldMapping=new CourseInstructor(course,oldOwner,CourseInstructorRole.OWNER);when(courses.findById(3)).thenReturn(Optional.of(course));when(courses.save(course)).thenReturn(course);when(users.findById(2)).thenReturn(Optional.of(next));when(mappings.findByCourseIdAndInstructorId(3,1)).thenReturn(Optional.of(oldMapping));when(mappings.findByCourseIdAndInstructorId(3,2)).thenReturn(Optional.empty());AssignCourseInstructorRequest request=new AssignCourseInstructorRequest();request.setInstructorId(2);request.setRole("OWNER");service.assignCourseInstructor(3,request);assertSame(next,course.getInstructor());assertEquals(CourseInstructorRole.CO_INSTRUCTOR,oldMapping.getRole());verify(mappings).save(oldMapping);verify(courses).save(course);}

}
