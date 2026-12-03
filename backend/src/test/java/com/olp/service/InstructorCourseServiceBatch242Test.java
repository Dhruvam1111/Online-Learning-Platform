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
class InstructorCourseServiceBatch242Test {

    @Test void discountTypeAloneIsRetainedInLegacyPricingPath(){CourseRepository courses=mock(CourseRepository.class);var s=new InstructorCourseService(courses,mock(UserRepository.class));User u=new User();u.setId(242);u.setRole("instructor");u.setAccountStatus("active");when(courses.save(any(Course.class))).thenAnswer(i->{Course c=i.getArgument(0);c.setId(243);return c;});CreateCourseRequest q=new CreateCourseRequest();q.setTitle("Networks");q.setPrice(null);q.setDiscountValue(null);q.setEnrollmentLimit(null);q.setDiscountType(DiscountType.FIXED);var r=s.createCourse(u,q);assertEquals(DiscountType.FIXED,r.getDiscountType());assertEquals(0,java.math.BigDecimal.ZERO.compareTo(r.getPrice()));assertEquals(0,java.math.BigDecimal.ZERO.compareTo(r.getDiscountValue()));}

}
