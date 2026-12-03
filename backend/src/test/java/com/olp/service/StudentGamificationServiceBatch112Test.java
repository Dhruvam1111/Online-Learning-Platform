package com.olp.service;

import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import java.util.*;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentGamificationServiceBatch112Test {
    @Mock StudentGamificationRepository gamificationRepository;
    @Mock GamificationPointLogRepository pointLogRepository;
    @Mock BadgeRepository badgeRepository;
    @Mock StudentBadgeRepository studentBadgeRepository;
    @Mock LearningChallengeRepository challengeRepository;
    @Mock StudentChallengeProgressRepository challengeProgressRepository;
    @Mock CourseGamificationRuleRepository courseRuleRepository;
    @Mock StudentLeaderboardPreferenceRepository leaderboardPreferenceRepository;
    @Mock EnrollmentRepository enrollmentRepository;
    @Mock CourseRepository courseRepository;
    @InjectMocks StudentGamificationService service;
    private User admin() { User u = new User("Admin", "admin@example.test", "unused", "admin"); u.setId(1); return u; }

    @Test void earnedAndUnearnedBadges() {
        User u=admin(); Badge a=new Badge(); a.setId(1); Badge b=new Badge(); b.setId(2); StudentBadge first=new StudentBadge(u,a); first.setAwardedAt(LocalDateTime.of(2025,1,1,0,0)); StudentBadge duplicate=new StudentBadge(u,a); duplicate.setAwardedAt(LocalDateTime.of(2025,1,2,0,0));
        when(badgeRepository.findAll()).thenReturn(List.of(a,b)); when(studentBadgeRepository.findByStudentId(1)).thenReturn(List.of(first,duplicate));
        var result=service.getAllBadgesForStudent(u); assertEquals(2,result.size()); assertTrue(result.get(0).getIsEarned()); assertEquals(first.getAwardedAt(),result.get(0).getAwardedAt()); assertFalse(result.get(1).getIsEarned()); assertNull(result.get(1).getAwardedAt());
    }
    @Test void createsGamificationForFirstActivity() {
        User u=admin(); when(gamificationRepository.save(any(StudentGamification.class))).thenAnswer(i -> i.getArgument(0));
        assertNotNull(service.getOrCreateGamification(u)); verify(gamificationRepository).save(any(StudentGamification.class));
    }
}
