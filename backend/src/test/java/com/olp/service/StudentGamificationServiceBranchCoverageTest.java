package com.olp.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Pageable;

import com.olp.dto.LeaderboardAliasRequest;
import com.olp.dto.LeaderboardAliasResponse;
import com.olp.dto.LeaderboardEntryDto;
import com.olp.dto.LearningChallengeResponse;
import com.olp.entity.Course;
import com.olp.entity.CourseGamificationRule;
import com.olp.entity.LearningChallenge;
import com.olp.entity.StudentGamification;
import com.olp.entity.StudentLeaderboardPreference;
import com.olp.entity.User;
import com.olp.repository.BadgeRepository;
import com.olp.repository.CourseGamificationRuleRepository;
import com.olp.repository.CourseRepository;
import com.olp.repository.EnrollmentRepository;
import com.olp.repository.GamificationPointLogRepository;
import com.olp.repository.LearningChallengeRepository;
import com.olp.repository.StudentBadgeRepository;
import com.olp.repository.StudentChallengeProgressRepository;
import com.olp.repository.StudentGamificationRepository;
import com.olp.repository.StudentLeaderboardPreferenceRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class StudentGamificationServiceBranchCoverageTest {

    @Mock private StudentGamificationRepository gamificationRepository;
    @Mock private GamificationPointLogRepository pointLogRepository;
    @Mock private BadgeRepository badgeRepository;
    @Mock private StudentBadgeRepository studentBadgeRepository;
    @Mock private LearningChallengeRepository challengeRepository;
    @Mock private StudentChallengeProgressRepository challengeProgressRepository;
    @Mock private CourseGamificationRuleRepository courseRuleRepository;
    @Mock private StudentLeaderboardPreferenceRepository leaderboardPreferenceRepository;
    @Mock private EnrollmentRepository enrollmentRepository;
    @Mock private CourseRepository courseRepository;

    private StudentGamificationService service;
    private User student;
    private Course course;

    @BeforeEach
    void setUp() {
        service = new StudentGamificationService(
                gamificationRepository, pointLogRepository, badgeRepository, studentBadgeRepository,
                challengeRepository, challengeProgressRepository, courseRuleRepository,
                leaderboardPreferenceRepository, enrollmentRepository, courseRepository
        );
        student = new User();
        student.setId(10);
        student.setName("Alice");

        course = new Course();
        course.setId(100);
        course.setTitle("Java");
        when(courseRepository.findById(100)).thenReturn(Optional.of(course));
        when(studentBadgeRepository.findByStudentId(10)).thenReturn(Collections.emptyList());
        when(gamificationRepository.computeRankByPoints(anyInt())).thenReturn(1);
    }

    @Test
    void recordActivity_ruleTogglesAndStreakMilestoneBranches() {
        StudentGamification sg = new StudentGamification(student);
        sg.setCurrentStreakDays(6);
        sg.setLongestStreakDays(6);
        sg.setLastActivityDate(LocalDate.now(ZoneOffset.UTC).minusDays(1));
        when(gamificationRepository.findByStudentId(10)).thenReturn(Optional.of(sg));

        // Rule with streakEnabled=false, badgesEnabled=false, challengesEnabled=false
        CourseGamificationRule disabledSub = new CourseGamificationRule();
        disabledSub.setGamificationEnabled(true);
        disabledSub.setStreakEnabled(false);
        disabledSub.setBadgesEnabled(false);
        disabledSub.setChallengesEnabled(false);
        when(courseRuleRepository.findByCourseId(100)).thenReturn(Optional.of(disabledSub));
        service.recordActivity(student, "QUIZ_PASSED", 100, "desc", 100);

        // Rule with streakEnabled=true, milestoneDays=null(->7), bonusPoints=null(->0) -> no milestone bonus
        disabledSub.setStreakEnabled(true);
        disabledSub.setStreakMilestoneDays(null);
        disabledSub.setStreakBonusPoints(null);
        service.recordActivity(student, "QUIZ_PASSED", 100, "desc", 100);

        // Rule with milestoneDays=0, bonusPoints=10 -> milestoneDays > 0 false
        sg.setLastActivityDate(LocalDate.now(ZoneOffset.UTC).minusDays(1));
        sg.setCurrentStreakDays(6);
        disabledSub.setStreakMilestoneDays(0);
        disabledSub.setStreakBonusPoints(10);
        service.recordActivity(student, "QUIZ_PASSED", 100, "desc", 100);

        // Rule with milestoneDays=7, bonusPoints=50, currentStreakDays=7 -> awards milestone
        sg.setLastActivityDate(LocalDate.now(ZoneOffset.UTC).minusDays(1));
        sg.setCurrentStreakDays(6);
        disabledSub.setStreakMilestoneDays(7);
        disabledSub.setStreakBonusPoints(50);
        disabledSub.setBadgesEnabled(true);
        disabledSub.setQuizBadgeMinPasses(null);
        disabledSub.setBadgeCriteriaJson("   ");
        when(badgeRepository.findByCode(anyString())).thenReturn(Optional.empty());
        service.recordActivity(student, "QUIZ_PASSED", 100, "desc", 100);
        verify(pointLogRepository, atLeastOnce()).save(argThat(l -> "STREAK_MILESTONE".equals(l.getActivityType())));
    }

    @Test
    void leaderboard_challenges_settings_andAliasBranches() {
        // Rule with gamificationEnabled=false vs leaderboardEnabled=false
        CourseGamificationRule rule = new CourseGamificationRule();
        rule.setCourse(course);
        rule.setGamificationEnabled(false);
        when(courseRuleRepository.findByCourseId(100)).thenReturn(Optional.of(rule));
        assertTrue(service.getLeaderboard(student, 100, 10).isEmpty());
        assertTrue(service.getActiveChallenges(student, 100).isEmpty());

        rule.setGamificationEnabled(true);
        rule.setLeaderboardEnabled(false);
        rule.setChallengesEnabled(false);
        assertTrue(service.getLeaderboard(student, 100, 10).isEmpty());
        assertTrue(service.getActiveChallenges(student, 100).isEmpty());

        // Global leaderboard with empty rows, limit=0, limit=101, forceAlias=false, aliasAllowed=false
        rule.setLeaderboardEnabled(true);
        rule.setLeaderboardTopLimit(null);
        rule.setLeaderboardAliasAllowed(false);
        rule.setLeaderboardForceAlias(false);
        StudentGamification sg = new StudentGamification(student);
        sg.setTotalPoints(50);
        when(gamificationRepository.findLeaderboard(any(Pageable.class))).thenReturn(List.of(sg));
        when(leaderboardPreferenceRepository.findGlobalForStudents(List.of(10))).thenReturn(Collections.emptyList());

        List<LeaderboardEntryDto> global0 = service.getLeaderboard(student, null, 0);
        assertEquals(1, global0.size());
        assertEquals("Alice", global0.get(0).getStudentName());
        assertEquals(1, service.getLeaderboard(student, null, 101).size());

        // Course leaderboard with forceAlias=true and blank aliasName -> defaultPseudonym
        rule.setLeaderboardTopLimit(5);
        rule.setLeaderboardForceAlias(true);
        when(enrollmentRepository.findEnrolledStudentsByCourseId(100)).thenReturn(List.of(student));
        when(gamificationRepository.findLeaderboardByStudentIds(eq(List.of(10)), any(Pageable.class))).thenReturn(List.of(sg));
        StudentLeaderboardPreference pref = new StudentLeaderboardPreference();
        pref.setStudent(student);
        pref.setUseAlias(true);
        pref.setAliasName("   ");
        when(leaderboardPreferenceRepository.findForStudentsAndCourse(List.of(10), 100)).thenReturn(List.of(pref));

        List<LeaderboardEntryDto> courseEntries = service.getLeaderboard(student, 100, 10);
        assertEquals(1, courseEntries.size());
        assertTrue(courseEntries.get(0).isAnonymousAlias());

        // getCourseLeaderboardWithMeta when rule == null vs non-null
        Map<String, Object> meta = service.getCourseLeaderboardWithMeta(student, 100, 10);
        assertEquals(true, meta.get("leaderboardEnabled"));
        when(courseRuleRepository.findByCourseId(100)).thenReturn(Optional.empty());
        Map<String, Object> metaNoRule = service.getCourseLeaderboardWithMeta(student, 100, 10);
        assertEquals(true, metaNoRule.get("leaderboardEnabled"));

        // getCourseGamificationSettingsForStudent with gamificationEnabled=false & true
        rule.setGamificationEnabled(false);
        when(courseRuleRepository.findByCourseId(100)).thenReturn(Optional.of(rule));
        Map<String, Object> settingsOff = service.getCourseGamificationSettingsForStudent(student, 100);
        assertEquals(false, settingsOff.get("streakEnabled"));

        rule.setGamificationEnabled(true);
        rule.setStreakEnabled(true);
        rule.setBadgesEnabled(true);
        rule.setChallengesEnabled(true);
        Map<String, Object> settingsOn = service.getCourseGamificationSettingsForStudent(student, 100);
        assertEquals(true, settingsOn.get("challengesEnabled"));

        // getActiveChallenges with course-linked challenge where course gamification is disabled
        LearningChallenge lcGlobal = new LearningChallenge(); lcGlobal.setId(1); lcGlobal.setCourse(null);
        LearningChallenge lcCourse = new LearningChallenge(); lcCourse.setId(2); lcCourse.setCourse(course);
        when(challengeRepository.findActiveChallenges(any())).thenReturn(List.of(lcGlobal, lcCourse));
        when(courseRuleRepository.findByCourseIdIn(anySet())).thenReturn(List.of(rule));
        rule.setGamificationEnabled(false);
        List<LearningChallengeResponse> active = service.getActiveChallenges(student, null);
        assertEquals(1, active.size());

        // getLeaderboardAliasPreference with blank aliasName & forceAlias=true, and updateLeaderboardAliasPreference
        rule.setGamificationEnabled(true);
        rule.setLeaderboardAliasAllowed(false);
        LeaderboardAliasRequest aliasReq = new LeaderboardAliasRequest();
        aliasReq.setCourseId(100);
        aliasReq.setUseAlias(true);
        assertThrows(IllegalStateException.class, () -> service.updateLeaderboardAliasPreference(student, aliasReq));

        aliasReq.setCourseId(null);
        aliasReq.setAliasName("   ");
        when(leaderboardPreferenceRepository.findGlobalByStudentId(10))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(pref));
        LeaderboardAliasResponse aliasRes = service.updateLeaderboardAliasPreference(student, aliasReq);
        assertTrue(aliasRes.isUseAlias());

        aliasReq.setUseAlias(false);
        aliasReq.setAliasName(null);
        pref.setUseAlias(false);
        LeaderboardAliasResponse cleared = service.updateLeaderboardAliasPreference(student, aliasReq);
        assertFalse(cleared.isUseAlias());
    }
}
