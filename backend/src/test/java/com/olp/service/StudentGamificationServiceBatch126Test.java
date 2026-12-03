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
class StudentGamificationServiceBatch126Test {

    final StudentGamificationRepository profiles=mock(StudentGamificationRepository.class);
    final StudentBadgeRepository badges=mock(StudentBadgeRepository.class);
    final CourseRepository courses=mock(CourseRepository.class);
    final StudentGamificationService service=new StudentGamificationService(profiles,mock(GamificationPointLogRepository.class),mock(BadgeRepository.class),badges,mock(LearningChallengeRepository.class),mock(StudentChallengeProgressRepository.class),mock(CourseGamificationRuleRepository.class),mock(StudentLeaderboardPreferenceRepository.class),mock(EnrollmentRepository.class),courses);
    User student(){User u=new User();u.setId(7);u.setRole("student");u.setName("Student");return u;}
    @Test void newProfileIsNotPersistedByRead(){when(profiles.findByStudentId(7)).thenReturn(Optional.empty());when(badges.findByStudentId(7)).thenReturn(List.of());var result=service.getProfile(student());assertEquals(0,result.getTotalPoints());assertEquals(1,result.getLevel());assertEquals(0,result.getTotalEarnedBadges());verify(profiles,never()).save(any());}
    @Test void earnedBadgeAppearsInProfile(){User u=student();Badge b=new Badge("FIRST","First activity","Learning started",null,0,"GENERAL");b.setId(8);StudentBadge earned=new StudentBadge(u,b);StudentGamification state=new StudentGamification(u);state.setTotalPoints(20);when(profiles.findByStudentId(7)).thenReturn(Optional.of(state));when(badges.findByStudentId(7)).thenReturn(List.of(earned));var result=service.getProfile(u);assertEquals(20,result.getTotalPoints());assertEquals(1,result.getTotalEarnedBadges());assertEquals("FIRST",result.getBadges().get(0).getCode());}
    @Test void aliasCannotReferenceMissingCourse(){LeaderboardAliasRequest request=new LeaderboardAliasRequest();request.setCourseId(9);request.setUseAlias(true);when(courses.findById(9)).thenReturn(Optional.empty());assertEquals("Course not found: 9",assertThrows(ResourceNotFoundException.class,()->service.updateLeaderboardAliasPreference(student(),request)).getMessage());}

}
