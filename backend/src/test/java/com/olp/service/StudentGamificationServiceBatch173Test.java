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
class StudentGamificationServiceBatch173Test {

    final StudentGamificationRepository points=mock(StudentGamificationRepository.class);
    final EnrollmentRepository enrollments=mock(EnrollmentRepository.class);
    final CourseGamificationRuleRepository rules=mock(CourseGamificationRuleRepository.class);
    final StudentLeaderboardPreferenceRepository prefs=mock(StudentLeaderboardPreferenceRepository.class);
    final StudentGamificationService service=new StudentGamificationService(points,mock(GamificationPointLogRepository.class),mock(BadgeRepository.class),mock(StudentBadgeRepository.class),mock(LearningChallengeRepository.class),mock(StudentChallengeProgressRepository.class),rules,prefs,enrollments,mock(CourseRepository.class));
    final User student=new User(); final CourseGamificationRule rule=new CourseGamificationRule();
    void setup(){student.setId(71);student.setName("Student 71");rule.setGamificationEnabled(true);rule.setLeaderboardEnabled(true);rule.setLeaderboardTopLimit(5);when(rules.findByCourseId(72)).thenReturn(Optional.of(rule));}
    @Test void courseLeaderboardUsesOnlyEnrolledStudentsAndCourseCap(){setup();rule.setLeaderboardForceAlias(true);when(enrollments.findEnrolledStudentsByCourseId(72)).thenReturn(List.of(student));when(points.findLeaderboardByStudentIds(List.of(71),org.springframework.data.domain.PageRequest.of(0,5))).thenReturn(List.of(new StudentGamification(student)));var result=service.getLeaderboard(student,72,99);assertEquals(1,result.size());assertTrue(result.get(0).isAnonymousAlias());assertEquals("Learner #1071",result.get(0).getStudentName());verify(points).findLeaderboardByStudentIds(List.of(71),org.springframework.data.domain.PageRequest.of(0,5));}
    @Test void disabledCourseLeaderboardDoesNotQueryScores(){setup();rule.setLeaderboardEnabled(false);assertTrue(service.getLeaderboard(student,72,5).isEmpty());verifyNoInteractions(points,enrollments);}
    @Test void forcedAliasUsesCoursePreferenceOverGlobalPreference(){setup();rule.setLeaderboardForceAlias(true);Course course=new Course();course.setId(72);StudentLeaderboardPreference global=new StudentLeaderboardPreference();global.setStudent(student);global.setAliasName("Global Alias");StudentLeaderboardPreference local=new StudentLeaderboardPreference();local.setStudent(student);local.setCourse(course);local.setAliasName("Course Alias");when(enrollments.findEnrolledStudentsByCourseId(72)).thenReturn(List.of(student));when(points.findLeaderboardByStudentIds(List.of(71),org.springframework.data.domain.PageRequest.of(0,5))).thenReturn(List.of(new StudentGamification(student)));when(prefs.findForStudentsAndCourse(List.of(71),72)).thenReturn(List.of(local,global));assertEquals("Course Alias",service.getLeaderboard(student,72,0).get(0).getDisplayAlias());}

}
