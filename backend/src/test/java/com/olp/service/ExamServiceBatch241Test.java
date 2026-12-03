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
class ExamServiceBatch241Test {

    @Test void omittedSchedulingOptionsUseDocumentedDefaults(){
        ExamRepository exams=mock(ExamRepository.class);CourseRepository courses=mock(CourseRepository.class);var s=new ExamService(exams,mock(ExamQuestionRepository.class),mock(ExamAttemptRepository.class),courses,mock(CourseInstructorRepository.class),mock(EnrollmentRepository.class),mock(CoursePrerequisiteRepository.class),mock(CourseProgressService.class),mock(QuestionRepository.class),mock(UserRepository.class),mock(ApplicationEventPublisher.class),mock(ExamBlueprintRepository.class),null);
        User u=new User();u.setId(241);u.setRole("admin");u.setAccountStatus("active");Course c=new Course();c.setId(242);when(courses.findById(242)).thenReturn(Optional.of(c));when(exams.save(any(Exam.class))).thenAnswer(i->{Exam e=i.getArgument(0);e.setId(243);return e;});
        ExamCreateRequest q=new ExamCreateRequest();q.setCourseId(242);q.setTitle("Exam");q.setStartWindow(LocalDateTime.of(2030,1,1,10,0));q.setEndWindow(q.getStartWindow().plusHours(1));q.setDurationMinutes(null);q.setMaxMarks(null);q.setMinProgressPercentage(null);q.setTimeZone(null);q.setMaxAttempts(null);q.setRequirePrerequisites(null);q.setRequireEnrollment(null);q.setStatus(null);
        var r=s.createExam(u,q);assertEquals(60,r.getDurationMinutes());assertEquals(0,new java.math.BigDecimal("100.00").compareTo(r.getMaxMarks()));assertEquals(0,java.math.BigDecimal.ZERO.compareTo(r.getMinProgressPercentage()));assertEquals("UTC",r.getTimeZone());assertEquals(1,r.getMaxAttempts());assertTrue(r.getRequireEnrollment());assertTrue(r.getRequirePrerequisites());assertEquals("SCHEDULED",r.getStatus());
    }

}
