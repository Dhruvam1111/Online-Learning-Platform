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
class InstructorGamificationServiceBatch179Test {

    final CourseRepository courses=mock(CourseRepository.class);final LearningChallengeRepository challenges=mock(LearningChallengeRepository.class);
    final InstructorGamificationService service=new InstructorGamificationService(courses,mock(CourseInstructorRepository.class),mock(CourseGamificationRuleRepository.class),mock(GamificationAdminLimitRepository.class),challenges,mock(StudentChallengeProgressRepository.class),mock(UserRepository.class));
    User admin(){User u=new User();u.setId(71);u.setRole("admin");Course c=new Course();c.setId(72);when(courses.findById(72)).thenReturn(Optional.of(c));return u;}
    CourseChallengeRequest request(){var r=new CourseChallengeRequest();r.setTitle("Practice networks");r.setTargetType("COMPLETE_LESSONS");r.setTargetCount(3);r.setPointsReward(20);r.setStartDate("2030-01-01");r.setEndDate("2030-01-02");return r;}
    @Test void missingOrBlankStartDateRejected(){User u=admin();for(String v:Arrays.asList(null," ")){var r=request();r.setStartDate(v);assertEquals("Both startDate and endDate are required.",assertThrows(IllegalArgumentException.class,()->service.createCourseChallenge(u,72,r)).getMessage());}verifyNoInteractions(challenges);}
    @Test void missingOrBlankEndDateRejected(){User u=admin();for(String v:Arrays.asList(null," ")){var r=request();r.setEndDate(v);assertEquals("Both startDate and endDate are required.",assertThrows(IllegalArgumentException.class,()->service.createCourseChallenge(u,72,r)).getMessage());}verifyNoInteractions(challenges);}

}
