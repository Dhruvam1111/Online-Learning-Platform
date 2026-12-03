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
class StudentGamificationServiceBatch189Test {

    final BadgeRepository badges=mock(BadgeRepository.class);final StudentBadgeRepository earned=mock(StudentBadgeRepository.class);final GamificationPointLogRepository logs=mock(GamificationPointLogRepository.class);
    final StudentGamificationService service=new StudentGamificationService(mock(StudentGamificationRepository.class),logs,badges,earned,mock(LearningChallengeRepository.class),mock(StudentChallengeProgressRepository.class),mock(CourseGamificationRuleRepository.class),null,mock(EnrollmentRepository.class),mock(CourseRepository.class));
    final User student=new User();final StudentGamification state=new StudentGamification(student);
    void award(String activity,CourseGamificationRule rule){student.setId(188);org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"checkAndAwardBadges",student,state,activity,rule);}
    void expectBadge(String activity,String code){Badge b=new Badge();b.setCode(code);when(badges.findByCode(code)).thenReturn(Optional.of(b));award(activity,null);ArgumentCaptor<StudentBadge> cap=ArgumentCaptor.forClass(StudentBadge.class);verify(earned).save(cap.capture());assertSame(b,cap.getValue().getBadge());}
    @Test void courseCompletionBadge(){expectBadge("COURSE_COMPLETED","COURSE_COMPLETED");}
    @Test void discussionBadge(){expectBadge("DISCUSSION_POST","ACTIVE_COMMUNICATOR");}
    @Test void enrollmentBadge(){expectBadge("FIRST_ENROLLMENT","FIRST_ENROLLMENT");}
    @Test void configuredStreakTargetAwardsMilestone(){CourseGamificationRule rule=new CourseGamificationRule();rule.setStreakMilestoneDays(5);state.setCurrentStreakDays(5);award("DAILY_LOGIN",rule);verify(badges).findByCode("STREAK_3_DAYS");verify(badges).findByCode("STREAK_7_DAYS");}
    @Test void quizBadgeRequiresConfiguredNumberOfPasses(){CourseGamificationRule rule=new CourseGamificationRule();rule.setQuizBadgeMinPasses(4);when(logs.countByStudentAndActivityType(188,"QUIZ_PASSED")).thenReturn(3L,4L);award("QUIZ_PASSED",rule);verify(badges,never()).findByCode("QUIZ_MASTER");award("QUIZ_PASSED",rule);verify(badges).findByCode("QUIZ_MASTER");}
    @Test void customCriteriaSkipDisabledInvalidAndUnmetRules(){CourseGamificationRule rule=new CourseGamificationRule();state.setTotalPoints(100);rule.setBadgeCriteriaJson("[{\"badgeCode\":\"DISABLED\",\"metricType\":\"POINTS\",\"threshold\":1,\"enabled\":false},{\"metricType\":\"POINTS\",\"threshold\":1},{\"badgeCode\":\"NO_THRESHOLD\",\"metricType\":\"POINTS\"},{\"badgeCode\":\"UNMET\",\"metricType\":\"POINTS\",\"threshold\":101},{\"badgeCode\":\"CUSTOM\",\"metricType\":\"POINTS\",\"threshold\":100}]");award("DAILY_LOGIN",rule);verify(badges).findByCode("CUSTOM");verifyNoMoreInteractions(badges);}

}
