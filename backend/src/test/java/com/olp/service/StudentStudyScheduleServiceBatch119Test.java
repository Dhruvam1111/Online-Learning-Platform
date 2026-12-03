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
class StudentStudyScheduleServiceBatch119Test {

    @Test void deletedEnrolledCourseCannotReceiveStudySession(){EnrollmentRepository enrollments=mock(EnrollmentRepository.class);CourseRepository courses=mock(CourseRepository.class);StudentStudySessionRepository sessions=mock(StudentStudySessionRepository.class);StudentStudyScheduleService service=new StudentStudyScheduleService(mock(UserRepository.class),enrollments,mock(StudentScheduleEnrollmentRepository.class),courses,sessions,mock(AssignmentRepository.class),mock(ExamRepository.class),mock(QuizRepository.class),mock(LectureRepository.class),mock(LectureProgressRepository.class));User student=new User();student.setId(1);student.setRole("student");Authentication auth=mock(Authentication.class);when(auth.isAuthenticated()).thenReturn(true);when(auth.getPrincipal()).thenReturn(student);when(enrollments.existsByStudentIdAndCourseId(1,2)).thenReturn(true);when(courses.findById(2)).thenReturn(Optional.empty());OffsetDateTime start=OffsetDateTime.parse("2026-12-01T10:00:00Z");StudySessionRequest request=new StudySessionRequest(2,"Revision",null,start,start.plusHours(1));ResponseStatusException e=assertThrows(ResponseStatusException.class,()->service.create(auth,request));assertEquals(404,e.getStatusCode().value());assertEquals("Course not found",e.getReason());verifyNoInteractions(sessions);}

}
