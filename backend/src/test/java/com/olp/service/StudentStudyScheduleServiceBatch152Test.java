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
class StudentStudyScheduleServiceBatch152Test {

    final EnrollmentRepository enrollments=mock(EnrollmentRepository.class);final CourseRepository courses=mock(CourseRepository.class);final StudentStudySessionRepository sessions=mock(StudentStudySessionRepository.class);
    final StudentStudyScheduleService service=new StudentStudyScheduleService(mock(UserRepository.class),enrollments,mock(StudentScheduleEnrollmentRepository.class),courses,sessions,mock(AssignmentRepository.class),mock(ExamRepository.class),mock(QuizRepository.class),mock(LectureRepository.class),mock(LectureProgressRepository.class),Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"),ZoneOffset.UTC));
    final OffsetDateTime start=OffsetDateTime.parse("2026-01-02T10:00:00+05:30");
    Authentication auth(){User u=new User();u.setId(7);u.setRole("student");Authentication a=mock(Authentication.class);when(a.isAuthenticated()).thenReturn(true);when(a.getPrincipal()).thenReturn(u);return a;}
    @Test void missingCourseIdIsBadRequest(){assertEquals(400,assertThrows(ResponseStatusException.class,()->service.create(auth(),new StudySessionRequest(null,"Study",null,start,start.plusHours(1)))).getStatusCode().value());verifyNoInteractions(enrollments,sessions);}
    @Test void nullNotesAreStoredAsNull(){Course c=new Course();c.setId(9);c.setTitle("Networks");when(enrollments.existsByStudentIdAndCourseId(7,9)).thenReturn(true);when(courses.findById(9)).thenReturn(Optional.of(c));when(sessions.save(any(StudentStudySession.class))).thenAnswer(i->i.getArgument(0));service.create(auth(),new StudySessionRequest(9," Study ",null,start,start.plusMinutes(15)));ArgumentCaptor<StudentStudySession> captor=ArgumentCaptor.forClass(StudentStudySession.class);verify(sessions).save(captor.capture());assertNull(captor.getValue().getNotes());assertEquals("Study",captor.getValue().getTitle());assertEquals(LocalDateTime.of(2026,1,2,4,30),captor.getValue().getStartsAtUtc());}
    @Test void authenticatedPrincipalCannotBeNull(){Authentication a=mock(Authentication.class);when(a.isAuthenticated()).thenReturn(true);assertEquals(401,assertThrows(ResponseStatusException.class,()->service.student(a)).getStatusCode().value());}

}
