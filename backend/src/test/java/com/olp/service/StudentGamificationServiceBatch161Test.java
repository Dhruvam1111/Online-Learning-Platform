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
class StudentGamificationServiceBatch161Test {

    final StudentLeaderboardPreferenceRepository preferences=mock(StudentLeaderboardPreferenceRepository.class);final CourseRepository courses=mock(CourseRepository.class);final CourseGamificationRuleRepository rules=mock(CourseGamificationRuleRepository.class);
    final StudentGamificationService service=new StudentGamificationService(mock(StudentGamificationRepository.class),mock(GamificationPointLogRepository.class),mock(BadgeRepository.class),mock(StudentBadgeRepository.class),mock(LearningChallengeRepository.class),mock(StudentChallengeProgressRepository.class),rules,preferences,mock(EnrollmentRepository.class),courses);
    final User student=new User();
    void setup(){student.setId(7);student.setName("Student Seven");}
    @Test void coursePreferenceOverridesGlobalPreference(){setup();StudentLeaderboardPreference p=new StudentLeaderboardPreference();p.setUseAlias(true);p.setAliasName("Course Alias");when(preferences.findByStudentIdAndCourseId(7,2)).thenReturn(Optional.of(p));var result=service.getLeaderboardAliasPreference(student,2);assertTrue(result.isUseAlias());assertEquals("Course Alias",result.getEffectiveDisplayName());verify(preferences,never()).findGlobalByStudentId(7);}
    @Test void blankRequestedAliasStoresDefaultPseudonym(){setup();LeaderboardAliasRequest req=new LeaderboardAliasRequest();req.setUseAlias(true);req.setAliasName(" ");service.updateLeaderboardAliasPreference(student,req);ArgumentCaptor<StudentLeaderboardPreference> cap=ArgumentCaptor.forClass(StudentLeaderboardPreference.class);verify(preferences).save(cap.capture());assertEquals("Learner #1007",cap.getValue().getAliasName());assertTrue(cap.getValue().getUseAlias());}
    @Test void disablingAliasWithBlankNameClearsStoredAlias(){setup();StudentLeaderboardPreference p=new StudentLeaderboardPreference();p.setAliasName("Old Alias");p.setUseAlias(true);when(preferences.findGlobalByStudentId(7)).thenReturn(Optional.of(p));LeaderboardAliasRequest req=new LeaderboardAliasRequest();req.setUseAlias(false);req.setAliasName(" ");var result=service.updateLeaderboardAliasPreference(student,req);assertNull(p.getAliasName());assertFalse(result.isUseAlias());assertEquals("Student Seven",result.getEffectiveDisplayName());verify(preferences).save(p);}

}
