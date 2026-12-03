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
class CourseSubmissionServiceBatch168Test {

    final CourseRepository courses=mock(CourseRepository.class);final CourseSubmissionRepository submissions=mock(CourseSubmissionRepository.class);final CourseSubmissionService service=new CourseSubmissionService(courses,submissions,null,null,null,null,mock(UserRepository.class));
    @Test void snapshotFallbackRetainsCourseIdentityWhenDetailsCannotBeRead(){User u=new User();u.setId(1);u.setRole("admin");u.setAccountStatus("active");Course c=spy(new Course());c.setId(2);c.setTitle("Networks");doThrow(new IllegalStateException("Cannot load details")).when(c).getLearningOutcomesList();when(submissions.save(any(CourseSubmission.class))).thenAnswer(i->i.getArgument(0));var response=service.triggerReReview(u,c,"Revision");assertEquals("{\"courseId\":2,\"title\":\"Networks\",\"status\":\"PENDING_REVIEW\"}",response.getSnapshotData());assertEquals("PENDING_REVIEW",response.getStatus());verify(courses).save(c);}

}
