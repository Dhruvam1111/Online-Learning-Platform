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
class ExamAttemptReviewServiceBatch230Test {

    @Test void updateNotesOnLegacyAttemptPreservesNoneStatusAndMarks(){ExamAttemptRepository attempts=mock(ExamAttemptRepository.class);ExamAttemptReviewHistoryRepository history=mock(ExamAttemptReviewHistoryRepository.class);var service=new ExamAttemptReviewService(attempts,history,mock(ExamRepository.class),mock(CourseRepository.class),null,mock(UserRepository.class),null);User admin=new User();admin.setId(230);admin.setRole("admin");User student=new User();student.setId(231);Course c=new Course();c.setId(232);Exam e=new Exam();e.setId(233);e.setCourse(c);ExamAttempt a=new ExamAttempt();a.setId(234);a.setExam(e);a.setStudent(student);a.setReviewStatus(null);a.setObtainedMarks(java.math.BigDecimal.TEN);when(attempts.findById(234)).thenReturn(Optional.of(a));when(attempts.save(a)).thenReturn(a);when(history.findByAttemptIdOrderByCreatedAtDesc(234)).thenReturn(List.of());service.reviewAttempt(admin,234,new ExamAttemptReviewRequest("UPDATE_NOTES",null,null,null));assertEquals(ExamAttemptReviewStatus.NONE,a.getReviewStatus());assertEquals(java.math.BigDecimal.TEN,a.getObtainedMarks());service.reviewAttempt(admin,234,new ExamAttemptReviewRequest("ESCALATE",null,null,"  "));assertEquals("Flagged integrity review escalation",a.getEscalationReason());assertEquals("MANUAL_AUDIT",a.getEscalationRecommendation());assertEquals(java.math.BigDecimal.TEN,a.getObtainedMarks());verify(history,times(2)).save(any());}

}
