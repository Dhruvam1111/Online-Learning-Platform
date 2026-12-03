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
class CourseDiscussionServiceBatch210Test {

    @Test void discussionAssociatesExistingLectureAndHandlesMissingLecture(){CourseDiscussionRepository discussions=mock(CourseDiscussionRepository.class);CourseRepository courses=mock(CourseRepository.class);EnrollmentRepository enrollments=mock(EnrollmentRepository.class);LectureRepository lectures=mock(LectureRepository.class);var service=new CourseDiscussionService(discussions,mock(DiscussionReplyRepository.class),mock(CourseDiscussionReplyRepository.class),mock(DiscussionModerationLogRepository.class),courses,mock(CourseInstructorRepository.class),lectures,enrollments,mock(UserRepository.class),mock(NotificationService.class));User student=new User();student.setId(210);student.setRole("student");student.setName("Learner");Course c=new Course();c.setId(211);c.setTitle("Networks");Lecture l=new Lecture();l.setId(212);l.setTitle("Routing");when(courses.findById(211)).thenReturn(Optional.of(c));when(enrollments.existsByStudentIdAndCourseId(210,211)).thenReturn(true);when(lectures.findById(212)).thenReturn(Optional.of(l));when(discussions.save(any(CourseDiscussion.class))).thenAnswer(i->i.getArgument(0));var result=service.createDiscussion(student,211,new CourseDiscussionRequest("Question","Routing question","GENERAL",212));assertEquals(Integer.valueOf(212),result.getLectureId());assertEquals("Routing",result.getLectureTitle());assertNull(service.createDiscussion(student,211,new CourseDiscussionRequest("Question","Routing question","GENERAL",213)).getLectureId());}

}
