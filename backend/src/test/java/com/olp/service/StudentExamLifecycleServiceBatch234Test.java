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
class StudentExamLifecycleServiceBatch234Test {

    @Test void exactEndBoundaryIsCompletedNotOngoing(){StudentExamReadRepository exams=mock(StudentExamReadRepository.class);var s=new StudentExamLifecycleService(exams,null,null,null,null,null);User u=new User();u.setId(234);u.setRole("student");Course c=new Course();c.setId(2);Exam e=new Exam();e.setId(3);e.setCourse(c);e.setTitle("Final");e.setStatus("PUBLISHED");e.setStartWindow(LocalDateTime.of(2030,1,1,9,0));e.setEndWindow(LocalDateTime.of(2030,1,1,10,0));s.setClock(Clock.fixed(Instant.parse("2030-01-01T10:00:00Z"),ZoneOffset.UTC));when(exams.findEnrolledExams(234)).thenReturn(List.of(e));assertEquals(1,s.list(u,"COMPLETED").size());assertTrue(s.list(u,"ONGOING").isEmpty());}

}
