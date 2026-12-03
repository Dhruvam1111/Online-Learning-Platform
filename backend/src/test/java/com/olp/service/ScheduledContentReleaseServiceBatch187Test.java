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
class ScheduledContentReleaseServiceBatch187Test {

    final LessonRepository lessons=mock(LessonRepository.class);final CourseInstructorRepository instructors=mock(CourseInstructorRepository.class);final ScheduledContentReleaseService service=new ScheduledContentReleaseService(mock(LectureMaterialRepository.class),lessons,instructors,mock(UserRepository.class),mock(ApplicationEventPublisher.class));
    @Test void coInstructorCanReadLessonReleaseSchedule(){User u=new User();u.setId(184);u.setRole("instructor");Course c=new Course();c.setId(185);CourseModule m=new CourseModule();m.setCourse(c);CourseSection s=new CourseSection();s.setModule(m);Lesson l=new Lesson();l.setId(186);l.setTitle("Routing");l.setSection(s);when(lessons.findById(186)).thenReturn(Optional.of(l));when(instructors.existsByCourseIdAndInstructorId(185,184)).thenReturn(true);assertNotNull(service.getLessonReleaseSchedule(u,186));verify(instructors).existsByCourseIdAndInstructorId(185,184);}

}
