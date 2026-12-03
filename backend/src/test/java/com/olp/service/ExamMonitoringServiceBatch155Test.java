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
class ExamMonitoringServiceBatch155Test {

    final ExamRepository exams=mock(ExamRepository.class);final ExamMonitoringConfigRepository configs=mock(ExamMonitoringConfigRepository.class);final CourseRepository courses=mock(CourseRepository.class);final CourseInstructorRepository instructors=mock(CourseInstructorRepository.class);
    final ExamMonitoringService service=new ExamMonitoringService(exams,configs,mock(ExamAttemptRepository.class),courses,instructors,mock(EnrollmentRepository.class));
    User actor(String role){User u=new User();u.setId(7);u.setRole(role);return u;}
    Exam exam(){Course c=new Course();c.setId(9);Exam e=new Exam();e.setId(11);e.setTitle("Networks");e.setCourse(c);when(exams.findById(11)).thenReturn(Optional.of(e));when(courses.findById(9)).thenReturn(Optional.of(c));return e;}
    @Test void negativeAndExcessiveFullscreenLimitsRejected(){exam();for(int limit:new int[]{-1,51}){ExamMonitoringConfigRequest r=new ExamMonitoringConfigRequest();r.setFullscreenExitLimit(limit);assertEquals("Fullscreen exit limit must be between 0 and 50",assertThrows(IllegalArgumentException.class,()->service.saveMonitoringConfig(actor("admin"),11,r)).getMessage());}verifyNoInteractions(configs);}
    @Test void nullFieldsPreserveExistingConfig(){Exam e=exam();ExamMonitoringConfig c=new ExamMonitoringConfig(e,true,7,true,4,true,true,true,true,"BLOCK","Original consent");c.setId(3);when(configs.findByExamId(11)).thenReturn(Optional.of(c));when(configs.save(c)).thenReturn(c);ExamMonitoringConfigRequest r=new ExamMonitoringConfigRequest();r.setTabSwitchDetection(null);r.setTabSwitchLimit(null);r.setRequireFullscreen(null);r.setFullscreenExitLimit(null);r.setRequireScreenShare(null);r.setRequireWebcam(null);r.setRequireMicrophone(null);r.setRequireStudentConsent(null);r.setUnsupportedBrowserPolicy(null);r.setConsentText(null);ExamMonitoringConfigResponse result=service.saveMonitoringConfig(actor("admin"),11,r);assertEquals(7,result.getTabSwitchLimit());assertEquals(4,result.getFullscreenExitLimit());assertEquals(Boolean.TRUE,result.getRequireWebcam());assertEquals("Original consent",result.getConsentText());assertEquals("WARN",result.getUnsupportedBrowserPolicy());verify(configs).save(c);}
    @Test void coInstructorCanReadMonitoringConfiguration(){exam();when(instructors.existsByCourseIdAndInstructorId(9,7)).thenReturn(true);assertEquals(11,service.getMonitoringConfig(actor("instructor"),11,true).getExamId());verify(instructors).existsByCourseIdAndInstructorId(9,7);}

}
