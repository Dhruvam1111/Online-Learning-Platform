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
class CourseSubmissionServiceBatch123Test {

    @Test void deletedCourseCannotBeResubmitted(){CourseRepository courses=mock(CourseRepository.class);CourseSubmissionRepository submissions=mock(CourseSubmissionRepository.class);CourseSubmissionService service=new CourseSubmissionService(courses,submissions,mock(CourseModuleRepository.class),mock(CourseSectionRepository.class),mock(LessonRepository.class),mock(LectureRepository.class),mock(UserRepository.class));User admin=new User();admin.setRole("admin");assertEquals("Course not found with id: 9",assertThrows(ResourceNotFoundException.class,()->service.resubmitCourse(admin,9,null)).getMessage());verifyNoInteractions(submissions);}

}
