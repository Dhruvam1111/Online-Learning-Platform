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
class AdminServiceBatch161Test {

    final CourseRepository courses=mock(CourseRepository.class);final AdminService service=new AdminService(mock(UserRepository.class),courses);
    void setup(){when(courses.summarizeCoursesByInstructor()).thenReturn(Arrays.asList(new Object[]{1,"Zebra","z@example.test",5L,3L},null,new Object[]{2,"alpha","a@example.test",6L,2L},new Object[]{3},new Object[]{null,"bad",null,0L,0L}));}
    @Test void performanceNameSortIsCaseInsensitiveAndSkipsInvalidRows(){setup();assertEquals(List.of(2,1),service.getInstructorPerformance("instructorName","asc").stream().map(InstructorPerformanceResponse::getInstructorId).toList());}
    @Test void publishedCourseSortUsesPublishedCountRatherThanTotal(){setup();assertEquals(List.of(1,2),service.getInstructorPerformance("publishedCourses","desc").stream().map(InstructorPerformanceResponse::getInstructorId).toList());}
    @Test void completionRateAndRatingSortAcceptMissingMetrics(){setup();assertEquals(2,service.getInstructorPerformance("completionRate","asc").size());assertEquals(2,service.getInstructorPerformance("averageRating","asc").size());}

}
