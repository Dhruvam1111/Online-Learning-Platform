package com.olp.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;

import com.olp.dto.BadgeCriterionDto;
import com.olp.dto.CourseChallengeRequest;
import com.olp.dto.CourseGamificationRulesRequest;
import com.olp.dto.CourseGamificationTogglesRequest;
import com.olp.entity.Course;
import com.olp.entity.CourseGamificationRule;
import com.olp.entity.GamificationAdminLimit;
import com.olp.entity.LearningChallenge;
import com.olp.entity.User;
import com.olp.repository.CourseGamificationRuleRepository;
import com.olp.repository.CourseInstructorRepository;
import com.olp.repository.CourseRepository;
import com.olp.repository.GamificationAdminLimitRepository;
import com.olp.repository.LearningChallengeRepository;
import com.olp.repository.StudentChallengeProgressRepository;
import com.olp.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class InstructorGamificationServiceBranchCoverageTest {

    @Mock private CourseRepository courseRepository;
    @Mock private CourseInstructorRepository courseInstructorRepository;
    @Mock private CourseGamificationRuleRepository ruleRepository;
    @Mock private GamificationAdminLimitRepository adminLimitRepository;
    @Mock private LearningChallengeRepository challengeRepository;
    @Mock private StudentChallengeProgressRepository challengeProgressRepository;
    @Mock private UserRepository userRepository;

    private InstructorGamificationService service;
    private User instructor;
    private User admin;
    private Course course;
    private GamificationAdminLimit limit;

    @BeforeEach
    void setUp() {
        service = new InstructorGamificationService(
                courseRepository, courseInstructorRepository, ruleRepository,
                adminLimitRepository, challengeRepository, challengeProgressRepository, userRepository);

        instructor = new User("Inst", "inst@olp.com", "pw", "instructor");
        instructor.setId(1);
        admin = new User("Adm", "adm@olp.com", "pw", "admin");
        admin.setId(2);

        course = new Course();
        course.setId(10);
        course.setTitle("Java");
        course.setInstructor(instructor);

        limit = GamificationAdminLimit.defaults();
        when(adminLimitRepository.findAllOrderByIdDesc()).thenReturn(List.of(limit));
        when(courseRepository.findById(10)).thenReturn(Optional.of(course));
        when(ruleRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(challengeRepository.save(any())).thenAnswer(i -> {
            LearningChallenge c = i.getArgument(0);
            if (c.getId() == null) c.setId(100);
            return c;
        });
    }

    @Test
    void rulesAndToggles_allValidationAndNullBranches() {
        CourseGamificationRule rule = CourseGamificationRule.defaultsForCourse(course);
        rule.setBadgeCriteriaJson("   ");
        when(ruleRepository.findByCourseId(10)).thenReturn(Optional.of(rule));

        // Badge criteria: null item skipped, invalid badgeCode, invalid metricType, threshold null/<1
        CourseGamificationRulesRequest rReq = new CourseGamificationRulesRequest();
        List<BadgeCriterionDto> list = new ArrayList<>();
        list.add(null);
        BadgeCriterionDto badCode = new BadgeCriterionDto();
        badCode.setBadgeCode(null);
        list.add(badCode);
        rReq.setBadgeCriteria(list);
        assertThrows(IllegalArgumentException.class, () -> service.upsertCourseRules(instructor, 10, rReq));

        badCode.setBadgeCode("A"); // too short
        assertThrows(IllegalArgumentException.class, () -> service.upsertCourseRules(instructor, 10, rReq));

        badCode.setBadgeCode("VALID_CODE");
        badCode.setMetricType(null);
        assertThrows(IllegalArgumentException.class, () -> service.upsertCourseRules(instructor, 10, rReq));

        badCode.setMetricType("POINTS");
        badCode.setThreshold(null);
        assertThrows(IllegalArgumentException.class, () -> service.upsertCourseRules(instructor, 10, rReq));

        badCode.setThreshold(5);
        assertNotNull(service.upsertCourseRules(instructor, 10, rReq));

        // updateCourseToggles: all null fields vs all non-null, forceAlias=false vs true
        CourseGamificationTogglesRequest tReq = new CourseGamificationTogglesRequest();
        assertNotNull(service.updateCourseToggles(instructor, 10, tReq));

        tReq.setLeaderboardEnabled(false);
        tReq.setChallengesEnabled(false);
        tReq.setLeaderboardAliasAllowed(false);
        tReq.setLeaderboardForceAlias(false);
        tReq.setLeaderboardTopLimit(10);
        assertNotNull(service.updateCourseToggles(instructor, 10, tReq));

        tReq.setLeaderboardForceAlias(true);
        assertEquals(Boolean.TRUE, service.updateCourseToggles(instructor, 10, tReq).get("leaderboardAliasAllowed"));
    }

    @Test
    void challenges_createUpdateToggleAndMapStatsBranches() {
        LearningChallenge ch = new LearningChallenge();
        ch.setId(100);
        ch.setCourse(course);
        ch.setIsActive(false);
        ch.setStartDate(LocalDateTime.now().minusDays(1));
        ch.setEndDate(LocalDateTime.now().plusDays(1));
        when(challengeRepository.findById(100)).thenReturn(Optional.of(ch));

        // updateCourseChallenge: becomingActive == true & limit reached
        CourseChallengeRequest cReq = new CourseChallengeRequest();
        cReq.setTitle("Challenge 1");
        cReq.setDescription(null);
        cReq.setTargetType("EARN_POINTS");
        cReq.setTargetCount(100);
        cReq.setPointsReward(null);
        cReq.setStartDate(LocalDateTime.now().minusDays(1).toString());
        cReq.setEndDate(LocalDateTime.now().plusDays(5).toString());
        cReq.setIsActive(null); // defaults to true

        when(challengeRepository.countActiveByCourseId(10)).thenReturn((long) limit.getMaxActiveChallengesPerCourse());
        assertThrows(IllegalStateException.class, () -> service.updateCourseChallenge(instructor, 10, 100, cReq));

        // becomingActive == false (already active) -> succeeds
        ch.setIsActive(true);
        when(challengeProgressRepository.countProgressByChallengeIds(anyList()))
                .thenReturn(Collections.singletonList(new Object[]{100, null, null}));
        assertNotNull(service.updateCourseChallenge(instructor, 10, 100, cReq));

        // Validation errors: null title, null targetType, null targetCount, null/empty dates
        cReq.setTitle(null);
        assertThrows(IllegalArgumentException.class, () -> service.updateCourseChallenge(instructor, 10, 100, cReq));
        cReq.setTitle("Valid");
        cReq.setTargetType(null);
        assertThrows(IllegalArgumentException.class, () -> service.updateCourseChallenge(instructor, 10, 100, cReq));
        cReq.setTargetType("PASS_QUIZZES");
        cReq.setTargetCount(null);
        assertThrows(IllegalArgumentException.class, () -> service.updateCourseChallenge(instructor, 10, 100, cReq));
        cReq.setTargetCount(5);
        cReq.setStartDate("   ");
        assertThrows(IllegalArgumentException.class, () -> service.updateCourseChallenge(instructor, 10, 100, cReq));
        cReq.setStartDate(LocalDateTime.now().toString());
        cReq.setEndDate("   ");
        assertThrows(IllegalArgumentException.class, () -> service.updateCourseChallenge(instructor, 10, 100, cReq));

        // mapChallengesWithStats with ch.course == null, future startDate, past endDate
        ch.setCourse(null);
        ch.setStartDate(LocalDateTime.now().plusDays(2));
        ch.setEndDate(LocalDateTime.now().plusDays(5));
        when(challengeRepository.findByCourseIdOrderByStartDateDesc(10)).thenReturn(List.of(ch));
        assertFalse(service.listCourseChallenges(admin, 10).get(0).isCurrentlyRunning());

        ch.setStartDate(LocalDateTime.now().minusDays(5));
        ch.setEndDate(LocalDateTime.now().minusDays(1));
        assertFalse(service.listCourseChallenges(admin, 10).get(0).isCurrentlyRunning());

        // resolveAndAuthorizeCourse: course.instructor == null & not co-instructor
        course.setInstructor(null);
        when(courseInstructorRepository.existsByCourseIdAndInstructorId(10, 1)).thenReturn(false);
        assertThrows(AccessDeniedException.class, () -> service.getCourseRules(instructor, 10));
    }
}
