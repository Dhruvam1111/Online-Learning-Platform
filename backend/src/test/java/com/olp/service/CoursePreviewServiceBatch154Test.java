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
class CoursePreviewServiceBatch154Test {

    final CourseRepository courses=mock(CourseRepository.class);final CoursePrerequisiteRepository prerequisites=mock(CoursePrerequisiteRepository.class);final CourseInstructorRepository instructors=mock(CourseInstructorRepository.class);final CoursePreviewService service=new CoursePreviewService(courses,null,null,null,null,instructors,null,prerequisites,null,null,mock(UserRepository.class));
    @Test void blankDescriptionAndCategoryAreReported(){User u=new User();u.setId(7);u.setRole("instructor");u.setAccountStatus("active");Course c=new Course();c.setId(9);c.setTitle("Networks");c.setDescription("  ");c.setCategory("  ");when(courses.findById(9)).thenReturn(Optional.of(c));when(instructors.existsByCourseIdAndInstructorId(9,7)).thenReturn(true);when(prerequisites.findByCourseIdOrderByIdAsc(9)).thenReturn(null);CoursePreviewResponse response=service.previewCourseAsStudent(u,9);assertTrue(response.isReadOnly());assertTrue(response.getMissingContentWarnings().contains("Course description is missing"));assertTrue(response.getMissingContentWarnings().contains("Course category is not set (defaulting to General)"));verify(courses,never()).save(any());}

}
