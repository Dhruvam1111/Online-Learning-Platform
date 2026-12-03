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
class ExamAttemptReviewServiceBatch130Test {

    final ExamAttemptRepository attempts=mock(ExamAttemptRepository.class);
    final CourseRepository courses=mock(CourseRepository.class);
    final CourseInstructorRepository associations=mock(CourseInstructorRepository.class);
    final ExamAttemptReviewService service=new ExamAttemptReviewService(attempts,mock(ExamAttemptReviewHistoryRepository.class),mock(ExamRepository.class),courses,associations,mock(UserRepository.class),mock(ApplicationEventPublisher.class));
    @Test void ownedAndCoInstructorCoursesAreCombinedWithoutDuplicates(){User u=new User();u.setId(1);u.setRole("instructor");Course a=new Course();a.setId(2);Course b=new Course();b.setId(3);CourseInstructor first=new CourseInstructor();first.setCourse(a);CourseInstructor second=new CourseInstructor();second.setCourse(b);when(courses.findByInstructorId(1)).thenReturn(List.of(a));when(associations.findByInstructorId(1)).thenReturn(List.of(first,second));when(attempts.findFlaggedByCourseIds(anyCollection(),isNull())).thenReturn(List.of());assertTrue(service.getFlaggedAttempts(u,null,null,null).isEmpty());verify(attempts).findFlaggedByCourseIds(argThat(ids->ids.size()==2&&ids.containsAll(List.of(2,3))),isNull());}

}
