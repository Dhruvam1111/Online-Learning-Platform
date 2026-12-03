package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.io.IOException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class StudentGamificationServiceBatch95Test {

    final StudentGamificationRepository games=mock(StudentGamificationRepository.class);
    final LearningChallengeRepository challenges=mock(LearningChallengeRepository.class);
    final StudentChallengeProgressRepository progress=mock(StudentChallengeProgressRepository.class);
    final CourseGamificationRuleRepository rules=mock(CourseGamificationRuleRepository.class);
    final StudentLeaderboardPreferenceRepository prefs=mock(StudentLeaderboardPreferenceRepository.class);
    final StudentGamificationService service=new StudentGamificationService(games,mock(GamificationPointLogRepository.class),mock(BadgeRepository.class),mock(StudentBadgeRepository.class),challenges,progress,rules,prefs,mock(EnrollmentRepository.class),mock(CourseRepository.class));
    User user(){User u=new User();u.setId(3);return u;}
    LearningChallenge challenge(){LearningChallenge c=new LearningChallenge();c.setId(5);c.setTargetType("EARN_POINTS");c.setTargetCount(10);c.setPointsReward(20);return c;}
    void update(User u,StudentGamification g,int points){ReflectionTestUtils.invokeMethod(service,"updateChallengeProgress",u,g,"LECTURE_COMPLETED",points,7);}
    @Test void completingChallengeAwardsRewardExactlyOnce(){User u=user();StudentGamification g=new StudentGamification(u);g.setTotalPoints(50);LearningChallenge c=challenge();StudentChallengeProgress p=new StudentChallengeProgress(u,c);p.setCurrentProgress(8);
        when(challenges.findActiveChallengesByCourse(eq(7),any(LocalDateTime.class))).thenReturn(List.of(c));when(progress.findByStudentIdAndChallengeId(3,5)).thenReturn(Optional.of(p));when(games.findByStudentId(3)).thenReturn(Optional.of(g));
        update(u,g,2);assertEquals(10,p.getCurrentProgress().intValue());assertTrue(p.getIsCompleted());assertEquals(70,g.getTotalPoints().intValue());assertNotNull(p.getCompletedAt());
        update(u,g,5);assertEquals(70,g.getTotalPoints().intValue());verify(games).save(g);verify(progress).save(p);
    }
    @Test void incompleteChallengePersistsProgressWithoutReward(){User u=user();StudentGamification g=new StudentGamification(u);LearningChallenge c=challenge();when(challenges.findActiveChallengesByCourse(eq(7),any(LocalDateTime.class))).thenReturn(List.of(c));
        update(u,g,3);verify(progress).save(argThat(p->p.getCurrentProgress()==3 && !Boolean.TRUE.equals(p.getIsCompleted())));verifyNoInteractions(games);
    }
    @Test void disabledCourseAndZeroIncrementDoNotCreateProgress(){User u=user();StudentGamification g=new StudentGamification(u);LearningChallenge c=challenge();Course course=new Course();course.setId(7);c.setCourse(course);CourseGamificationRule rule=new CourseGamificationRule();rule.setCourse(course);rule.setGamificationEnabled(true);rule.setChallengesEnabled(false);
        when(challenges.findActiveChallengesByCourse(eq(7),any(LocalDateTime.class))).thenReturn(List.of(c));when(rules.findByCourseIdIn(Set.of(7))).thenReturn(List.of(rule));update(u,g,10);verifyNoInteractions(progress);
        rule.setChallengesEnabled(true);update(u,g,0);verifyNoInteractions(progress);
    }
    @Test void coursePreferenceOverridesGlobalPreference(){User u=user();Course c=new Course();c.setId(7);StudentGamification g=new StudentGamification(u);StudentLeaderboardPreference global=new StudentLeaderboardPreference();global.setStudent(u);StudentLeaderboardPreference local=new StudentLeaderboardPreference();local.setStudent(u);local.setCourse(c);
        when(prefs.findForStudentsAndCourse(List.of(3),7)).thenReturn(List.of(local,global));Map<Integer,StudentLeaderboardPreference> result=ReflectionTestUtils.invokeMethod(service,"loadLeaderboardPreferences",List.of(g),7);assertSame(local,result.get(3));
    }

}
