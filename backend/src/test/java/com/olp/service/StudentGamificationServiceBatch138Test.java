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
class StudentGamificationServiceBatch138Test {

    final StudentGamificationRepository profiles=mock(StudentGamificationRepository.class);
    final GamificationPointLogRepository logs=mock(GamificationPointLogRepository.class);
    final BadgeRepository badges=mock(BadgeRepository.class);
    final StudentBadgeRepository earned=mock(StudentBadgeRepository.class);
    final LearningChallengeRepository challenges=mock(LearningChallengeRepository.class);
    final StudentGamificationService service=new StudentGamificationService(profiles,logs,badges,earned,challenges,mock(StudentChallengeProgressRepository.class),mock(CourseGamificationRuleRepository.class),mock(StudentLeaderboardPreferenceRepository.class),mock(EnrollmentRepository.class),mock(CourseRepository.class));
    final User student=new User();
    StudentGamification profile(LocalDate last,int streak){student.setId(1);StudentGamification p=new StudentGamification(student);p.setLastActivityDate(last);p.setCurrentStreakDays(streak);p.setLongestStreakDays(streak);when(profiles.findByStudentId(1)).thenReturn(Optional.of(p));return p;}
    @Test void firstQuizPassAwardsBadgeAndPoints(){StudentGamification p=profile(null,0);Badge b=new Badge();b.setCode("QUIZ_MASTER");when(badges.findByCode("QUIZ_MASTER")).thenReturn(Optional.of(b));var result=service.recordActivity(student,"QUIZ_PASSED",2,"Passed quiz");assertEquals(25,p.getTotalPoints());assertEquals(25,result.getTotalPoints());assertEquals(1,p.getCurrentStreakDays());ArgumentCaptor<StudentBadge> saved=ArgumentCaptor.forClass(StudentBadge.class);verify(earned).save(saved.capture());assertSame(b,saved.getValue().getBadge());assertSame(student,saved.getValue().getStudent());}
    @Test void consecutiveDayIncreasesStreakAndLongest(){StudentGamification p=profile(LocalDate.now(ZoneOffset.UTC).minusDays(1),2);service.recordActivity(student,"DAILY_LOGIN",2,"Login");assertEquals(3,p.getCurrentStreakDays());assertEquals(3,p.getLongestStreakDays());verify(badges).findByCode("STREAK_3_DAYS");}
    @Test void missedDaysResetCurrentStreakButPreserveLongest(){StudentGamification p=profile(LocalDate.now(ZoneOffset.UTC).minusDays(4),5);service.recordActivity(student,"DAILY_LOGIN",2,"Login");assertEquals(1,p.getCurrentStreakDays());assertEquals(5,p.getLongestStreakDays());}
    @Test void previouslyEarnedBadgeIsNotSavedAgain(){profile(LocalDate.now(ZoneOffset.UTC),1);when(earned.existsByStudentIdAndBadgeCode(1,"PERFECT_EXAM")).thenReturn(true);service.recordActivity(student,"EXAM_PASSED",2,"Passed exam");verify(badges,never()).findByCode("PERFECT_EXAM");verify(earned,never()).save(any());}

}
