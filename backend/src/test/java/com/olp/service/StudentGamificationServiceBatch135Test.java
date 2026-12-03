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
class StudentGamificationServiceBatch135Test {

    final LearningChallengeRepository challenges=mock(LearningChallengeRepository.class);
    final StudentChallengeProgressRepository progress=mock(StudentChallengeProgressRepository.class);
    final StudentGamificationService service=new StudentGamificationService(mock(StudentGamificationRepository.class),mock(GamificationPointLogRepository.class),mock(BadgeRepository.class),mock(StudentBadgeRepository.class),challenges,progress,mock(CourseGamificationRuleRepository.class),mock(StudentLeaderboardPreferenceRepository.class),mock(EnrollmentRepository.class),mock(CourseRepository.class));
    @Test void duplicateProgressKeepsFirstAndMissingProgressDefaultsToZero(){User student=new User();student.setId(1);LearningChallenge a=new LearningChallenge();a.setId(2);LearningChallenge b=new LearningChallenge();b.setId(3);StudentChallengeProgress first=new StudentChallengeProgress();first.setChallenge(a);first.setCurrentProgress(4);first.setIsCompleted(false);StudentChallengeProgress duplicate=new StudentChallengeProgress();duplicate.setChallenge(a);duplicate.setCurrentProgress(9);duplicate.setIsCompleted(true);when(challenges.findActiveChallenges(any(LocalDateTime.class))).thenReturn(List.of(a,b));when(progress.findByStudentId(1)).thenReturn(List.of(first,duplicate));var result=service.getActiveChallenges(student,null);assertEquals(List.of(2,3),result.stream().map(LearningChallengeResponse::getId).toList());assertEquals(4,result.get(0).getCurrentProgress());assertFalse(result.get(0).getIsCompleted());assertEquals(0,result.get(1).getCurrentProgress());assertFalse(result.get(1).getIsCompleted());}

}
