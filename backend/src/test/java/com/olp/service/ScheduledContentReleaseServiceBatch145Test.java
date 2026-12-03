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
class ScheduledContentReleaseServiceBatch145Test {

    final LectureMaterialRepository materials=mock(LectureMaterialRepository.class);final LessonRepository lessons=mock(LessonRepository.class);final ApplicationEventPublisher events=mock(ApplicationEventPublisher.class);final ScheduledContentReleaseService service=new ScheduledContentReleaseService(materials,lessons,mock(CourseInstructorRepository.class),mock(UserRepository.class),events);
    @Test void pastLessonReleaseImmediatelyPublishesEvent(){User admin=new User();admin.setId(1);admin.setRole("admin");Course c=new Course();c.setId(2);CourseModule m=new CourseModule();m.setCourse(c);CourseSection s=new CourseSection();s.setModule(m);Lesson lesson=new Lesson();lesson.setId(3);lesson.setTitle("Intro");lesson.setSection(s);when(lessons.findById(3)).thenReturn(Optional.of(lesson));when(lessons.save(lesson)).thenReturn(lesson);service.scheduleLessonRelease(admin,3,new ScheduleContentReleaseRequest("2020-01-01T12:00:00","UTC"));assertEquals(Boolean.TRUE,lesson.getIsReleased());assertEquals(LocalDateTime.of(2020,1,1,12,0),lesson.getReleaseAt());verify(events).publishEvent(any(com.olp.event.ContentReleasedEvent.class));}
    @Test void dueMaterialWithBrokenHierarchyStillReleases(){LectureMaterial m=new LectureMaterial();m.setLessonId(3);m.setTitle("Notes");Lesson lesson=new Lesson();when(lessons.findById(3)).thenReturn(Optional.of(lesson));when(materials.findDueUnreleasedMaterials(any(LocalDateTime.class))).thenReturn(List.of(m));when(lessons.findDueUnreleasedLessons(any(LocalDateTime.class))).thenReturn(List.of());assertEquals(1,service.publishDueContentItems());assertEquals(Boolean.TRUE,m.getIsReleased());verify(materials).save(m);verify(events).publishEvent(any(com.olp.event.ContentReleasedEvent.class));}

}
