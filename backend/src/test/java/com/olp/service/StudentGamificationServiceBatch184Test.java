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
class StudentGamificationServiceBatch184Test {

    final StudentGamificationRepository points=mock(StudentGamificationRepository.class);final GamificationPointLogRepository logs=mock(GamificationPointLogRepository.class);final CourseGamificationRuleRepository rules=mock(CourseGamificationRuleRepository.class);final BadgeRepository badges=mock(BadgeRepository.class);final StudentBadgeRepository earned=mock(StudentBadgeRepository.class);final LearningChallengeRepository challenges=mock(LearningChallengeRepository.class);
    final StudentGamificationService service=new StudentGamificationService(points,logs,badges,earned,challenges,mock(StudentChallengeProgressRepository.class),rules,null,mock(EnrollmentRepository.class),mock(CourseRepository.class));final User student=new User();final CourseGamificationRule rule=new CourseGamificationRule();final StudentGamification state=new StudentGamification(student);
    void setup(){student.setId(184);student.setName("Student");rule.setGamificationEnabled(true);rule.setStreakEnabled(true);rule.setBadgesEnabled(false);rule.setChallengesEnabled(false);rule.setPointsDailyLogin(8);rule.setStreakMilestoneDays(3);rule.setStreakBonusPoints(20);state.setCurrentStreakDays(2);state.setLongestStreakDays(2);state.setLastActivityDate(LocalDate.now(ZoneOffset.UTC).minusDays(1));when(rules.findByCourseId(185)).thenReturn(Optional.of(rule));when(points.findByStudentId(184)).thenReturn(Optional.of(state));}
    @Test void milestoneAwardsConfiguredBonusOnlyOnce(){setup();var result=service.recordActivity(student,"DAILY_LOGIN",null,"Login",185);assertEquals(28,result.getTotalPoints());assertEquals(3,result.getCurrentStreakDays());var next=service.recordActivity(student,"DAILY_LOGIN",null,"Login again",185);assertEquals(36,next.getTotalPoints());ArgumentCaptor<GamificationPointLog> capture=ArgumentCaptor.forClass(GamificationPointLog.class);verify(logs,times(3)).save(capture.capture());assertEquals(1L,capture.getAllValues().stream().filter(l->"STREAK_MILESTONE".equals(l.getActivityType())).count());}
    @Test void disabledGamificationDoesNotAwardPoints(){setup();rule.setGamificationEnabled(false);assertEquals(0,service.recordActivity(student,"DAILY_LOGIN",null,"Login",185).getTotalPoints());verify(points,never()).save(any());verifyNoInteractions(logs);}
    @Test void unavailableAliasRepositoryRejectsUpdate(){setup();assertEquals("Leaderboard alias preferences are unavailable.",assertThrows(IllegalStateException.class,()->service.updateLeaderboardAliasPreference(student,new LeaderboardAliasRequest())).getMessage());}
    @Test void unauthenticatedActivityAndBadgeLookupAreRejected(){assertThrows(InvalidCredentialsException.class,()->service.recordActivity(null,"DAILY_LOGIN",null,"Login",185));assertThrows(InvalidCredentialsException.class,()->service.getAllBadgesForStudent(null));verifyNoInteractions(points,logs,rules,badges);}

}
