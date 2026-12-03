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
class StudentGamificationServiceBatch237Test {

    @Test void challengeIncrementsRespectActivityAndNonnegativePoints(){var s=new StudentGamificationService(null,null,null,null,null,null,null,null,null,null);StudentGamification g=new StudentGamification();g.setCurrentStreakDays(8);for(String[] c:new String[][]{{"PASS_EXAMS","QUIZ_PASSED"},{"SUBMIT_ASSIGNMENTS","LECTURE_COMPLETED"},{"DISCUSSION_POSTS","EXAM_PASSED"},{"COMPLETE_LESSONS","DISCUSSION_POST"}}){assertEquals(0,org.springframework.test.util.ReflectionTestUtils.<Integer>invokeMethod(s,"computeChallengeIncrement",c[0],c[1],5,g));}assertEquals(0,org.springframework.test.util.ReflectionTestUtils.<Integer>invokeMethod(s,"computeChallengeIncrement","EARN_POINTS","EXAM_PASSED",-2,g));assertEquals(8,org.springframework.test.util.ReflectionTestUtils.<Integer>invokeMethod(s,"computeChallengeIncrement","STREAK_DAYS","EXAM_PASSED",1,g));}

}
