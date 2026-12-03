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
class InstructorCourseServiceBatch250Test {

    @Test void registeredOwnerCanRemoveCoInstructorFromLegacyCourseWithoutPrimaryOwner(){
        var courses=mock(CourseRepository.class);var mappings=mock(CourseInstructorRepository.class);var service=new InstructorCourseService(courses,mock(UserRepository.class),mappings,null);
        User owner=new User();owner.setId(250);owner.setRole("instructor");owner.setAccountStatus("active");User other=new User();other.setId(251);
        Course course=new Course();course.setId(252);CourseInstructor mapping=new CourseInstructor(course,other,CourseInstructorRole.CO_INSTRUCTOR);course.setInstructors(new ArrayList<>(List.of(mapping)));
        when(courses.findById(252)).thenReturn(Optional.of(course));when(mappings.existsByCourseIdAndInstructorIdAndRole(252,250,CourseInstructorRole.OWNER)).thenReturn(true);when(mappings.findByCourseIdAndInstructorId(252,251)).thenReturn(Optional.of(mapping));
        service.removeCourseInstructor(owner,252,251);assertTrue(course.getInstructors().isEmpty());verify(mappings).delete(mapping);
    }

}
