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
class InstructorCourseServiceBatch196Test {

    final CourseRepository courses=mock(CourseRepository.class); final CourseInstructorRepository links=mock(CourseInstructorRepository.class); final CoursePrerequisiteRepository prereqs=mock(CoursePrerequisiteRepository.class); final CourseAuditService audit=mock(CourseAuditService.class);
    final InstructorCourseService s=new InstructorCourseService(courses,mock(UserRepository.class),links,prereqs,null,null,null,null,null,audit,null,null);
    final User owner=new User(); final Course c=new Course();
    void setup(){owner.setId(196);owner.setRole("instructor");owner.setAccountStatus("active");c.setId(197);c.setInstructor(owner);c.setTitle("Networks");c.setCategory("General");c.setStatus(CourseStatus.DRAFT);when(courses.findById(197)).thenReturn(Optional.of(c));when(courses.save(c)).thenReturn(c);}
    @Test void statusChangeRecordsBothStates(){setup();UpdateCourseStatusRequest r=new UpdateCourseStatusRequest();r.setStatus("PUBLISHED");s.updateCourseStatus(owner,197,r);assertEquals(CourseStatus.PUBLISHED,c.getStatus());verify(audit).recordAudit(c,owner,"COURSE_STATUS_CHANGE","status",Map.of("status","DRAFT"),Map.of("status","PUBLISHED"));}
    @Test void ordinaryEditCreatesAuditEntry(){setup();UpdateCourseRequest r=new UpdateCourseRequest();r.setTitle("Routing");s.updateCourse(owner,197,r);assertEquals("Routing",c.getTitle());verify(audit).recordAudit(eq(c),eq(owner),eq("COURSE_EDIT"),anyString(),anyMap(),anyMap());}
    @Test void secondaryOwnerCannotBeRemoved(){setup();User u=new User();u.setId(198);CourseInstructor ci=new CourseInstructor(c,u,CourseInstructorRole.OWNER);when(links.findByCourseIdAndInstructorId(197,198)).thenReturn(Optional.of(ci));assertEquals("Cannot remove a course owner",assertThrows(IllegalStateException.class,()->s.removeCourseInstructor(owner,197,198)).getMessage());verify(links,never()).delete(any());}
    @Test void noAuditBackendReturnsEmptyHistory(){setup();var noAudit=new InstructorCourseService(courses,mock(UserRepository.class));assertTrue(noAudit.getCourseAudits(owner,197).isEmpty());}
    @Test void deletedCourseCannotBeModifiedOrRemoved(){setup();c.setDeleted(true);assertThrows(ResourceNotFoundException.class,()->s.updateCourse(owner,197,new UpdateCourseRequest()));assertThrows(ResourceNotFoundException.class,()->s.deleteCourse(owner,197));assertThrows(ResourceNotFoundException.class,()->s.archiveCourse(owner,197));verify(courses,never()).save(any());}
    @Test void prerequisitePersistenceInfersTypesAndSkipsNull(){setup();CoursePrerequisiteRequest skill=new CoursePrerequisiteRequest();skill.setTitle("Java");CoursePrerequisiteRequest dependency=new CoursePrerequisiteRequest();dependency.setRequiredCourseId(198);Course other=new Course();other.setId(198);other.setTitle("Basics");when(courses.findById(198)).thenReturn(Optional.of(other));when(prereqs.save(any(CoursePrerequisite.class))).thenAnswer(i->i.getArgument(0));org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"persistPrerequisites",c,Arrays.asList(null,skill,dependency));assertEquals(2,c.getPrerequisites().size());verify(prereqs,times(2)).save(any(CoursePrerequisite.class));}

}
