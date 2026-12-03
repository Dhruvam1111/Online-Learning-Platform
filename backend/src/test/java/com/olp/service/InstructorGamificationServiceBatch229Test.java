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
class InstructorGamificationServiceBatch229Test {

    final InstructorGamificationService service=new InstructorGamificationService(mock(CourseRepository.class),mock(CourseInstructorRepository.class),mock(CourseGamificationRuleRepository.class),mock(GamificationAdminLimitRepository.class),mock(LearningChallengeRepository.class),mock(StudentChallengeProgressRepository.class),mock(UserRepository.class));
    @Test void badgeLimitsRejectMissingMetricThresholdAndOutOfRangeStreak(){GamificationAdminLimit limits=GamificationAdminLimit.defaults();for(BadgeCriterionDto bad:List.of(new BadgeCriterionDto("VALID",null,1,true),new BadgeCriterionDto("VALID","POINTS",null,true),new BadgeCriterionDto("VALID","STREAK_DAYS",limits.getMaxStreakDays()+1,true),new BadgeCriterionDto("VALID","STREAK_DAYS",0,true))){assertThrows(IllegalArgumentException.class,()->org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"validateAndNormalizeBadgeCriteria",List.of(bad),limits));}}
    @Test void normalizesBadgeMetricAndCode(){GamificationAdminLimit limits=GamificationAdminLimit.defaults();List<BadgeCriterionDto> result=org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"validateAndNormalizeBadgeCriteria",List.of(new BadgeCriterionDto(" network_badge "," quizzes_passed ",2,true)),limits);assertEquals("NETWORK_BADGE",result.get(0).getBadgeCode());assertEquals("QUIZZES_PASSED",result.get(0).getMetricType());assertEquals(Integer.valueOf(2),result.get(0).getThreshold());}

}
