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
class InstructorRosterServiceBatch207Test {

    @Test void certificateCountsAsCompletionEvenWithoutLearningItems(){var enrollments=mock(EnrollmentRepository.class);var courses=mock(CourseRepository.class);var certs=mock(CertificateRepository.class);var jdbc=mock(JdbcTemplate.class);var service=new InstructorRosterService(enrollments,courses,mock(CourseInstructorRepository.class),mock(LessonRepository.class),mock(LessonProgressRepository.class),mock(LectureRepository.class),mock(LectureProgressRepository.class),certs,mock(UserRepository.class),jdbc);User admin=new User();admin.setId(207);admin.setRole("admin");User student=new User();student.setId(209);Course c=new Course();c.setId(208);c.setTitle("Course");when(courses.findById(208)).thenReturn(Optional.of(c));Certificate cert=new Certificate();cert.setStudent(student);when(certs.findByCourseId(208)).thenReturn(List.of(new Certificate(),cert));Enrollment e=new Enrollment();e.setStudent(student);e.setCourse(c);e.setEnrolledAt(LocalDateTime.now().minusDays(60));when(enrollments.findByCourseIdOrderByEnrolledAtDesc(208)).thenReturn(List.of(e));var summary=service.getRosterSummary(208,admin);assertEquals(1L,summary.getTotalEnrolled());assertEquals(1L,summary.getCompletedCount());assertEquals(0L,summary.getNotStartedCount());}

}
