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
class StudentPerformanceServiceBatch233Test {

    @Test void orphanEnrollmentIsIgnoredAndEmptyOverviewHasNoAverage(){StudentPerformanceReadRepository read=mock(StudentPerformanceReadRepository.class);CourseProgressService progress=mock(CourseProgressService.class);var s=new StudentPerformanceService(read,null,progress,null,null,null);User u=new User();u.setId(233);u.setRole("student");Enrollment orphan=mock(Enrollment.class);when(read.enrollments(233)).thenReturn(List.of(orphan));when(read.exams(233)).thenReturn(List.of());when(read.quizzes(233)).thenReturn(List.of());when(read.assignments(233)).thenReturn(List.of());var result=s.overview(u);assertEquals(0,result.enrolledCourseCount());assertEquals(0,result.publishedResultCount());assertNull(result.averageCourseCompletionPercentage());assertNull(result.averageAssessmentPercentage());verifyNoInteractions(progress);}

}
