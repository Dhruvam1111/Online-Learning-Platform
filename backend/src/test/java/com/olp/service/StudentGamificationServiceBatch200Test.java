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
class StudentGamificationServiceBatch200Test {

    final StudentGamificationRepository points=mock(StudentGamificationRepository.class);final LearningChallengeRepository challenges=mock(LearningChallengeRepository.class);final CourseGamificationRuleRepository rules=mock(CourseGamificationRuleRepository.class);final StudentLeaderboardPreferenceRepository prefs=mock(StudentLeaderboardPreferenceRepository.class);final EnrollmentRepository enroll=mock(EnrollmentRepository.class);final CourseRepository courses=mock(CourseRepository.class);
    final StudentGamificationService s=new StudentGamificationService(points,mock(GamificationPointLogRepository.class),mock(BadgeRepository.class),mock(StudentBadgeRepository.class),challenges,mock(StudentChallengeProgressRepository.class),rules,prefs,enroll,courses);
    final User student=new User(); final Course c=new Course();final CourseGamificationRule rule=new CourseGamificationRule();
    void setup(){student.setId(196);student.setName("Student");c.setId(197);rule.setGamificationEnabled(true);rule.setLeaderboardEnabled(true);rule.setLeaderboardAliasAllowed(true);rule.setChallengesEnabled(true);when(courses.findById(197)).thenReturn(Optional.of(c));when(rules.findByCourseId(197)).thenReturn(Optional.of(rule));}
    @Test void enabledLeaderboardMetadataIncludesEntries(){setup();when(enroll.findEnrolledStudentsByCourseId(197)).thenReturn(List.of(student));when(points.findLeaderboardByStudentIds(eq(List.of(196)),any(org.springframework.data.domain.Pageable.class))).thenReturn(List.of(new StudentGamification(student)));var result=s.getCourseLeaderboardWithMeta(student,197,5);assertEquals(true,result.get("leaderboardEnabled"));assertEquals(1,((List<?>)result.get("entries")).size());}
    @Test void courseChallengeQueryIsUsedOnlyWhenEnabled(){setup();assertTrue(s.getActiveChallenges(student,197).isEmpty());verify(challenges).findActiveChallengesByCourse(eq(197),any(LocalDateTime.class));rule.setChallengesEnabled(false);assertTrue(s.getActiveChallenges(student,197).isEmpty());verifyNoMoreInteractions(challenges);}
    @Test void courseAliasUpdatesExistingPreference(){setup();StudentLeaderboardPreference pref=new StudentLeaderboardPreference();pref.setStudent(student);pref.setCourse(c);when(prefs.findByStudentIdAndCourseId(196,197)).thenReturn(Optional.of(pref));LeaderboardAliasRequest req=new LeaderboardAliasRequest();req.setCourseId(197);req.setUseAlias(true);req.setAliasName(" Learning Star ");assertEquals("Learning Star",s.updateLeaderboardAliasPreference(student,req).getEffectiveDisplayName());verify(prefs).save(pref);}
    @Test void absentPreferenceBackendUsesRealName(){setup();var noPrefs=new StudentGamificationService(points,mock(GamificationPointLogRepository.class),mock(BadgeRepository.class),mock(StudentBadgeRepository.class),challenges,mock(StudentChallengeProgressRepository.class),rules,null,enroll,courses);assertEquals("Student",noPrefs.getLeaderboardAliasPreference(student,197).getEffectiveDisplayName());}

}
