package com.olp.service;
import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.repository.*;
import com.olp.exception.ResourceNotFoundException;
import org.junit.jupiter.api.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import java.time.LocalDateTime;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class InstructorGamificationServiceTest {
    private final CourseRepository courses = mock(CourseRepository.class);
    private final CourseInstructorRepository co = mock(CourseInstructorRepository.class);
    private final CourseGamificationRuleRepository rules = mock(CourseGamificationRuleRepository.class);
    private final GamificationAdminLimitRepository limits = mock(GamificationAdminLimitRepository.class);
    private final LearningChallengeRepository challenges = mock(LearningChallengeRepository.class);
    private final StudentChallengeProgressRepository progress = mock(StudentChallengeProgressRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final InstructorGamificationService service = new InstructorGamificationService(courses,co,rules,limits,challenges,progress,users);
    private final User instructor = user(1,"instructor"), admin = user(2,"admin"), other = user(3,"instructor");
    private final Course course = new Course(instructor,"Networks","Course");
    private static User user(int id,String role) { User u=new User("Test", "u"+id+"@example.com","hash",role,"active"); u.setId(id); return u; }
    @BeforeEach void setup() {
        course.setId(10); when(courses.findById(10)).thenReturn(Optional.of(course));
        when(rules.save(any(CourseGamificationRule.class))).thenAnswer(i->i.getArgument(0));
        when(limits.save(any(GamificationAdminLimit.class))).thenAnswer(i->i.getArgument(0));
        when(challenges.save(any(LearningChallenge.class))).thenAnswer(i->{LearningChallenge c=i.getArgument(0); if(c.getId()==null)c.setId(20);return c;});
    }
    @Test void resolvesAuthentication() {
        assertThrows(AccessDeniedException.class,()->service.resolveUser(null)); Authentication a=mock(Authentication.class);
        assertThrows(AccessDeniedException.class,()->service.resolveUser(a)); when(a.isAuthenticated()).thenReturn(true);
        when(a.getPrincipal()).thenReturn(instructor); assertSame(instructor,service.resolveUser(a));
        when(a.getPrincipal()).thenReturn("email"); when(a.getName()).thenReturn("email");
        assertThrows(AccessDeniedException.class,()->service.resolveUser(a)); when(users.findByEmail("email")).thenReturn(Optional.of(instructor)); assertSame(instructor,service.resolveUser(a));
    }
    @Test void readsAndUpdatesAdminLimits() {
        assertEquals(50,service.getAdminLimits().getMaxPointsPerLecture());
        GamificationAdminLimitsDto req=new GamificationAdminLimitsDto(); req.setMaxPointsPerLecture(80);
        assertThrows(AccessDeniedException.class,()->service.updateAdminLimits(instructor,req));
        assertThrows(IllegalArgumentException.class,()->service.updateAdminLimits(admin,null));
        assertEquals(80,service.updateAdminLimits(admin,req).getMaxPointsPerLecture());
        GamificationAdminLimit existing=GamificationAdminLimit.defaults(); existing.setId(1); when(limits.findAllOrderByIdDesc()).thenReturn(List.of(existing));
        assertEquals(80,service.updateAdminLimits(admin,req).getMaxPointsPerLecture());
        req.setMaxPointsPerLecture(1001); assertThrows(IllegalArgumentException.class,()->service.updateAdminLimits(admin,req));
        req.setMaxPointsPerLecture(50); req.setMinStreakDays(20); req.setMaxStreakDays(10); assertThrows(IllegalArgumentException.class,()->service.updateAdminLimits(admin,req));
    }
    @Test void enforcesCoursePermissions() {
        assertFalse(service.getCourseRules(instructor,10).isCustomConfigured());
        assertEquals(10,service.getCourseRules(admin,10).getCourseId());
        assertThrows(AccessDeniedException.class,()->service.getCourseRules(null,10));
        assertThrows(AccessDeniedException.class,()->service.getCourseRules(user(4,"student"),10));
        assertThrows(AccessDeniedException.class,()->service.getCourseRules(other,10));
        assertThrows(ResourceNotFoundException.class,()->service.getCourseRules(admin,999));
        when(co.existsByCourseIdAndInstructorId(10,3)).thenReturn(true); assertEquals(10,service.getCourseRules(other,10).getCourseId());
    }
    @Test void savesRulesAndNormalizesBadges() {
        CourseGamificationRulesRequest r=new CourseGamificationRulesRequest(); r.setGamificationEnabled(false); r.setStreakEnabled(false); r.setBadgesEnabled(true);
        r.setPointsLectureCompleted(15); r.setBadgeCriteria(Arrays.asList(null,new BadgeCriterionDto(" points_1 "," points ",20,true),new BadgeCriterionDto("STREAK_1","STREAK_DAYS",7,true),new BadgeCriterionDto("QUIZ_1","QUIZZES_PASSED",2,false)));
        var result=service.upsertCourseRules(instructor,10,r);
        assertTrue(result.isCustomConfigured()); assertFalse(result.isGamificationEnabled()); assertEquals(15,result.getPointsLectureCompleted()); assertEquals(3,result.getBadgeCriteria().size()); assertEquals("POINTS_1",result.getBadgeCriteria().get(0).getBadgeCode());
        CourseGamificationRule existing=CourseGamificationRule.defaultsForCourse(course); existing.setBadgeCriteriaJson("not-json"); when(rules.findByCourseId(10)).thenReturn(Optional.of(existing));
        assertTrue(service.getCourseRules(instructor,10).getBadgeCriteria().isEmpty());
        assertThrows(IllegalArgumentException.class,()->service.upsertCourseRules(instructor,10,null));
        r.setPointsLectureCompleted(1000); assertThrows(IllegalArgumentException.class,()->service.upsertCourseRules(instructor,10,r));
    }
    @Test void rejectsInvalidBadgeCriteria() {
        CourseGamificationRulesRequest r=new CourseGamificationRulesRequest();
        for(var b:List.of(new BadgeCriterionDto(null,"POINTS",1,true),new BadgeCriterionDto("VALID","UNKNOWN",1,true),new BadgeCriterionDto("VALID","POINTS",null,true),new BadgeCriterionDto("VALID","POINTS",10001,true),new BadgeCriterionDto("VALID","STREAK_DAYS",1,true),new BadgeCriterionDto("VALID","QUIZZES_PASSED",501,true))) {
            r.setBadgeCriteria(List.of(b)); assertThrows(IllegalArgumentException.class,()->service.upsertCourseRules(instructor,10,r));
        }
        r.setBadgeCriteria(Collections.nCopies(26,new BadgeCriterionDto("VALID","POINTS",1,true))); assertThrows(IllegalArgumentException.class,()->service.upsertCourseRules(instructor,10,r));
    }
    @Test void updatesLeaderboardAndChallengeToggles() {
        assertEquals(true,service.getCourseToggles(instructor,10).get("leaderboardEnabled"));
        CourseGamificationTogglesRequest r=new CourseGamificationTogglesRequest(); r.setLeaderboardEnabled(false);r.setChallengesEnabled(false);r.setLeaderboardAliasAllowed(false);r.setLeaderboardForceAlias(true);r.setLeaderboardTopLimit(50);
        var out=service.updateCourseToggles(instructor,10,r); assertEquals(false,out.get("leaderboardEnabled")); assertEquals(true,out.get("leaderboardAliasAllowed")); assertEquals(50,out.get("leaderboardTopLimit"));
        r.setLeaderboardTopLimit(4); assertThrows(IllegalArgumentException.class,()->service.updateCourseToggles(instructor,10,r));
        r.setLeaderboardTopLimit(101); assertThrows(IllegalArgumentException.class,()->service.updateCourseToggles(instructor,10,r));
        assertThrows(IllegalArgumentException.class,()->service.updateCourseToggles(instructor,10,null));
    }
    private CourseChallengeRequest validChallenge() {
        CourseChallengeRequest r=new CourseChallengeRequest();r.setTitle(" Complete lessons ");r.setDescription(" Goal ");r.setTargetType(" complete_lessons ");r.setTargetCount(3);r.setStartDate("2026-01-01");r.setEndDate("2026-01-05T12:00:00");return r;
    }
    @Test void createsUpdatesListsTogglesAndDeletesChallenge() {
        assertTrue(service.listCourseChallenges(instructor,10).isEmpty());
        when(progress.countProgressByChallengeIds(anyCollection())).thenReturn(Collections.singletonList(new Object[]{20,5L,2L}));
        var r=validChallenge(); var created=service.createCourseChallenge(instructor,10,r); assertEquals(20,created.getId()); assertEquals("COMPLETE_LESSONS",created.getTargetType());assertEquals(50,created.getPointsReward());assertEquals(5L,created.getParticipantsCount());
        LearningChallenge saved=new LearningChallenge(course,"Original",null,50,"COMPLETE_LESSONS",3,LocalDateTime.of(2020,1,1,0,0),LocalDateTime.of(2030,1,1,0,0),true); saved.setId(20);
        when(challenges.findById(20)).thenReturn(Optional.of(saved)); when(challenges.findByCourseIdOrderByStartDateDesc(10)).thenReturn(List.of(saved));
        assertTrue(service.listCourseChallenges(instructor,10).get(0).isActive());
        r.setIsActive(false);r.setTargetType("EARN_POINTS");r.setTargetCount(100); r.setPointsReward(10);assertFalse(service.updateCourseChallenge(instructor,10,20,r).isActive());
        assertTrue(service.toggleCourseChallenge(instructor,10,20).isActive()); assertFalse(service.toggleCourseChallenge(instructor,10,20).isActive());
        service.deleteCourseChallenge(instructor,10,20);verify(challenges).delete(saved);
        assertThrows(ResourceNotFoundException.class,()->service.deleteCourseChallenge(instructor,10,999));
    }
    @Test void validatesChallengeFieldsAndCapacity() {
        assertThrows(IllegalArgumentException.class,()->service.createCourseChallenge(instructor,10,null));
        var r=validChallenge();r.setTitle("x");assertThrows(IllegalArgumentException.class,()->service.createCourseChallenge(instructor,10,r));
        r.setTitle("Valid");r.setTargetType("bad");assertThrows(IllegalArgumentException.class,()->service.createCourseChallenge(instructor,10,r));
        r.setTargetType("COMPLETE_LESSONS");r.setTargetCount(0);assertThrows(IllegalArgumentException.class,()->service.createCourseChallenge(instructor,10,r));
        r.setTargetCount(3);r.setPointsReward(501);assertThrows(IllegalArgumentException.class,()->service.createCourseChallenge(instructor,10,r));
        r.setPointsReward(50);r.setStartDate("bad");assertThrows(IllegalArgumentException.class,()->service.createCourseChallenge(instructor,10,r));
        r.setStartDate("2026-01-01T00:00:00");r.setEndDate("bad");assertThrows(IllegalArgumentException.class,()->service.createCourseChallenge(instructor,10,r));
        r.setEndDate("2025-01-01");assertThrows(IllegalArgumentException.class,()->service.createCourseChallenge(instructor,10,r));
        r.setEndDate("2026-01-05");when(challenges.countActiveByCourseId(10)).thenReturn(10L);assertThrows(IllegalStateException.class,()->service.createCourseChallenge(instructor,10,r));
        r.setIsActive(false);assertFalse(service.createCourseChallenge(instructor,10,r).isActive());
    }
}
