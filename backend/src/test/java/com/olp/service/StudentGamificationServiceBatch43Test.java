package com.olp.service;

import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentGamificationServiceBatch43Test {

    @Mock
    private StudentGamificationRepository gamificationRepository;

    @Mock
    private GamificationPointLogRepository pointLogRepository;

    @Mock
    private BadgeRepository badgeRepository;

    @Mock
    private StudentBadgeRepository studentBadgeRepository;

    @Mock
    private LearningChallengeRepository challengeRepository;

    @Mock
    private StudentChallengeProgressRepository challengeProgressRepository;

    @InjectMocks
    private StudentGamificationService gamificationService;

    private User student;
    private StudentGamification profile;

    @BeforeEach
    void setUp() {
        student = new User();
        student.setId(5);
        student.setName("Charlie");

        profile = new StudentGamification(student);
        profile.setId(1);
        profile.setTotalPoints(120);
        profile.setCurrentStreakDays(3);
        profile.setLongestStreakDays(5);
        profile.setLastActivityDate(LocalDate.now());
        profile.setLevel(2);
    }

    @Mock CourseGamificationRuleRepository courseRules;
    @Mock StudentLeaderboardPreferenceRepository preferences;
    @Mock EnrollmentRepository enrollments;
    @Mock CourseRepository courses;


    @Test void disabledCourseHidesLeaderboardAndChallenges() {
        CourseGamificationRule rule = new CourseGamificationRule();
        rule.setGamificationEnabled(false);
        when(courseRules.findByCourseId(9)).thenReturn(Optional.of(rule));
        assertTrue(gamificationService.getLeaderboard(student, 9, 10).isEmpty());
        assertTrue(gamificationService.getActiveChallenges(student, 9).isEmpty());
        var meta = gamificationService.getCourseLeaderboardWithMeta(student, 9, 10);
        assertEquals(false, meta.get("leaderboardEnabled"));
        assertEquals(List.of(), meta.get("entries"));
        var settings = gamificationService.getCourseGamificationSettingsForStudent(student, 9);
        assertEquals(false, settings.get("gamificationEnabled"));
        assertEquals(false, settings.get("badgesEnabled"));
        verifyNoInteractions(challengeRepository, gamificationRepository);
    }
    @Test void missingCourseRuleUsesDefaultSettings() {
        var settings = gamificationService.getCourseGamificationSettingsForStudent(student, 9);
        assertEquals(9, settings.get("courseId"));
        assertTrue(((java.util.Map<?, ?>) settings.get("pointsPerActivity")).containsKey("DAILY_LOGIN"));
        assertEquals("Charlie", gamificationService.getLeaderboardAliasPreference(student, 9).getEffectiveDisplayName());
    }
    @Test void forcedAliasUsesPseudonym() {
        CourseGamificationRule rule = new CourseGamificationRule();
        rule.setLeaderboardForceAlias(true);
        when(courseRules.findByCourseId(9)).thenReturn(Optional.of(rule));
        var result = gamificationService.getLeaderboardAliasPreference(student, 9);
        assertTrue(result.isUseAlias());
        assertEquals("Learner #1005", result.getEffectiveDisplayName());
    }
    @Test void globalAliasIsTrimmedAndPersisted() {
        LeaderboardAliasRequest request = new LeaderboardAliasRequest();
        request.setUseAlias(true); request.setAliasName("  Study Star  ");
        when(preferences.save(any(StudentLeaderboardPreference.class))).thenAnswer(i -> {
            StudentLeaderboardPreference saved = i.getArgument(0);
            when(preferences.findGlobalByStudentId(5)).thenReturn(Optional.of(saved));
            return saved;
        });
        var result = gamificationService.updateLeaderboardAliasPreference(student, request);
        assertTrue(result.isUseAlias());
        assertEquals("Study Star", result.getEffectiveDisplayName());
        verify(preferences).save(any(StudentLeaderboardPreference.class));
    }
    @Test void aliasValidationRejectsInvalidCharactersAndMissingRequest() {
        LeaderboardAliasRequest request = new LeaderboardAliasRequest();
        request.setUseAlias(true); request.setAliasName("bad@alias");
        assertThrows(IllegalArgumentException.class, () -> gamificationService.updateLeaderboardAliasPreference(student, request));
        assertThrows(IllegalArgumentException.class, () -> gamificationService.updateLeaderboardAliasPreference(student, null));
        verifyNoInteractions(preferences);
    }
    @Test void disabledCourseRejectsAliasOptIn() {
        Course c = new Course(); c.setId(9);
        CourseGamificationRule rule = new CourseGamificationRule(); rule.setLeaderboardAliasAllowed(false);
        when(courses.findById(9)).thenReturn(Optional.of(c));
        when(courseRules.findByCourseId(9)).thenReturn(Optional.of(rule));
        LeaderboardAliasRequest request = new LeaderboardAliasRequest(); request.setCourseId(9); request.setUseAlias(true);
        assertThrows(IllegalStateException.class, () -> gamificationService.updateLeaderboardAliasPreference(student, request));
        verifyNoInteractions(preferences);
    }
    @Test void unauthenticatedUserCannotReadSettingsOrChallenges() {
        assertThrows(com.olp.exception.InvalidCredentialsException.class, () -> gamificationService.getProfile(null));
        assertThrows(com.olp.exception.InvalidCredentialsException.class, () -> gamificationService.getCourseLeaderboardWithMeta(null, 9, 10));
        assertThrows(com.olp.exception.InvalidCredentialsException.class, () -> gamificationService.getActiveChallenges(null, 9));
        assertThrows(com.olp.exception.InvalidCredentialsException.class, () -> gamificationService.getCourseGamificationSettingsForStudent(null, 9));
        assertThrows(com.olp.exception.InvalidCredentialsException.class, () -> gamificationService.getLeaderboardAliasPreference(null, 9));
        assertThrows(com.olp.exception.InvalidCredentialsException.class, () -> gamificationService.updateLeaderboardAliasPreference(null, null));
    }
    @Test void courseLeaderboardWithNoEnrolledStudentsIsEmpty() {
        when(enrollments.findEnrolledStudentsByCourseId(9)).thenReturn(List.of());
        assertTrue(gamificationService.getLeaderboard(student, 9, 10).isEmpty());
        verifyNoInteractions(gamificationRepository);
    }

}
