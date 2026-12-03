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
class InstructorGamificationServiceBatch156Test {

    final CourseRepository courses=mock(CourseRepository.class);final LearningChallengeRepository challenges=mock(LearningChallengeRepository.class);final GamificationAdminLimitRepository limits=mock(GamificationAdminLimitRepository.class);final InstructorGamificationService service=new InstructorGamificationService(courses,mock(CourseInstructorRepository.class),mock(CourseGamificationRuleRepository.class),limits,challenges,mock(StudentChallengeProgressRepository.class),mock(UserRepository.class));
    final User admin=new User();
    LearningChallenge setup(){admin.setId(7);admin.setRole("admin");Course c=new Course();c.setId(9);when(courses.findById(9)).thenReturn(Optional.of(c));LearningChallenge ch=new LearningChallenge();ch.setId(11);ch.setCourse(c);ch.setIsActive(false);when(challenges.findById(11)).thenReturn(Optional.of(ch));return ch;}
    CourseChallengeRequest request(){CourseChallengeRequest r=new CourseChallengeRequest();r.setTitle("Practice networks");r.setTargetType("COMPLETE_LESSONS");r.setTargetCount(3);r.setPointsReward(20);r.setStartDate("2030-01-01");r.setEndDate("2030-01-03");r.setIsActive(true);return r;}
    @Test void updateCannotActivateWhenCourseAtCapacity(){LearningChallenge ch=setup();when(challenges.countActiveByCourseId(9)).thenReturn(10L);assertTrue(assertThrows(IllegalStateException.class,()->service.updateCourseChallenge(admin,9,11,request())).getMessage().contains("Maximum active challenges"));assertFalse(ch.getIsActive());verify(challenges,never()).save(any());}
    @Test void toggleCannotActivateWhenCourseAtCapacity(){LearningChallenge ch=setup();when(challenges.countActiveByCourseId(9)).thenReturn(10L);assertThrows(IllegalStateException.class,()->service.toggleCourseChallenge(admin,9,11));assertFalse(ch.getIsActive());verify(challenges,never()).save(any());}
    @Test void challengeFromDifferentCourseCannotBeDeleted(){LearningChallenge ch=setup();Course other=new Course();other.setId(99);ch.setCourse(other);assertThrows(IllegalArgumentException.class,()->service.deleteCourseChallenge(admin,9,11));verify(challenges,never()).delete(any());}
    @Test void challengeWithNoCourseCannotBeDeleted(){LearningChallenge ch=setup();ch.setCourse(null);assertThrows(IllegalArgumentException.class,()->service.deleteCourseChallenge(admin,9,11));verify(challenges,never()).delete(any());}

}
