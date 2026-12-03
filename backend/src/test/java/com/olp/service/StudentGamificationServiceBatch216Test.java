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
class StudentGamificationServiceBatch216Test {

    final StudentGamificationRepository points=mock(StudentGamificationRepository.class);final LearningChallengeRepository challenges=mock(LearningChallengeRepository.class);final StudentChallengeProgressRepository progress=mock(StudentChallengeProgressRepository.class);
    final StudentGamificationService service=new StudentGamificationService(points,mock(GamificationPointLogRepository.class),mock(BadgeRepository.class),mock(StudentBadgeRepository.class),challenges,progress,mock(CourseGamificationRuleRepository.class),mock(StudentLeaderboardPreferenceRepository.class),mock(EnrollmentRepository.class),mock(CourseRepository.class));
    void scenario(int oldProgress,int streak,int expected,boolean completed){User u=new User();u.setId(216);StudentGamification g=new StudentGamification(u);g.setCurrentStreakDays(streak);g.setTotalPoints(20);LearningChallenge c=new LearningChallenge();c.setId(217);c.setTargetType("STREAK_DAYS");c.setTargetCount(7);c.setPointsReward(30);StudentChallengeProgress p=new StudentChallengeProgress(u,c);p.setCurrentProgress(oldProgress);when(challenges.findActiveChallenges(any(LocalDateTime.class))).thenReturn(List.of(c));when(progress.findByStudentIdAndChallengeId(216,217)).thenReturn(Optional.of(p));when(points.findByStudentId(216)).thenReturn(Optional.of(g));org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"updateChallengeProgress",u,g,"DAILY_LOGIN",0,(Integer)null);assertEquals(expected,p.getCurrentProgress());assertEquals(completed,p.getIsCompleted());assertEquals(completed?50:20,g.getTotalPoints());verify(progress).save(p);}
    @Test void streakProgressNeverDecreases(){scenario(5,3,5,false);}
    @Test void streakCompletionAwardsPoints(){scenario(5,7,7,true);}

}
