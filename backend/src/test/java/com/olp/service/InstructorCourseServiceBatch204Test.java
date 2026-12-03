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
class InstructorCourseServiceBatch204Test {

    @Test void missingOwnerAndNullCourseResponseHandled(){var s=new InstructorCourseService(mock(CourseRepository.class),mock(UserRepository.class),null,mock(CoursePrerequisiteRepository.class),null,null,mock(CoursePricingService.class));assertEquals(Boolean.FALSE,org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"isCourseOwner",new Course(),new User()));assertEquals(Boolean.FALSE,org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"isCourseOwner",null,new User()));assertNull(org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"enrichCourseResponse",(Object)null));}

}
