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
class InstructorCourseServiceBatch219Test {

    @Test void batchEnrichmentSkipsNullCoursesAndMalformedEnrollmentRows(){EnrollmentRepository enrollments=mock(EnrollmentRepository.class);InstructorCourseService service=new InstructorCourseService(mock(CourseRepository.class),mock(UserRepository.class),null,null,null,enrollments,null);Course a=new Course();a.setId(218);Course b=new Course();b.setId(219);Course draft=new Course();when(enrollments.countEnrollmentsByCourseIds(List.of(218,219))).thenReturn(Arrays.asList(null,new Object[]{218},new Object[]{"invalid",5L},new Object[]{218,"invalid"},new Object[]{218,12L},new Object[]{219,3L}));List<CourseResponse> result=org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"enrichCourseResponses",Arrays.asList(a,null,b,draft));assertEquals(3,result.size());assertEquals(12L,result.get(0).getEnrollmentCount());assertEquals(3L,result.get(1).getEnrollmentCount());assertNull(result.get(2).getId());assertEquals(0L,result.get(2).getEnrollmentCount());}
    @Test void nullAggregatedCountsAreHandled(){EnrollmentRepository enrollments=mock(EnrollmentRepository.class);InstructorCourseService service=new InstructorCourseService(mock(CourseRepository.class),mock(UserRepository.class),null,null,null,enrollments,null);Course a=new Course();a.setId(218);Course b=new Course();b.setId(219);when(enrollments.countEnrollmentsByCourseIds(List.of(218,219))).thenReturn(null);List<CourseResponse> result=org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"enrichCourseResponses",List.of(a,b));assertEquals(2,result.size());assertTrue(result.stream().allMatch(c->c.getEnrollmentCount()==0));}

}
