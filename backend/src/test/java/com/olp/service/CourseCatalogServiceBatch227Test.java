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
class CourseCatalogServiceBatch227Test {

    @Test void fallbackPricingHandlesLegacyNullPrice(){CourseRepository courses=mock(CourseRepository.class);var service=new CourseCatalogService(courses,null,null,null,null,null);Course course=mock(Course.class);when(course.getId()).thenReturn(227);when(course.getTitle()).thenReturn("Legacy");when(course.getPrice()).thenReturn(null);when(courses.findById(227)).thenReturn(Optional.of(course));var result=service.getCoursePricing(227);assertEquals(java.math.BigDecimal.ZERO,result.getBasePrice());assertEquals(java.math.BigDecimal.ZERO,result.getInstructorPrice());assertEquals("Legacy",result.getCourseTitle());}

}
