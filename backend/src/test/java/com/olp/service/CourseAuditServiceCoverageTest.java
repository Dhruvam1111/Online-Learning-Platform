package com.olp.service;

import com.olp.entity.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CourseAuditServiceCoverageTest {
    private final CourseAuditRepository audits = mock(CourseAuditRepository.class);
    private final CourseRepository courses = mock(CourseRepository.class);
    private final CourseInstructorRepository instructors = mock(CourseInstructorRepository.class);
    private final CourseAuditService service = new CourseAuditService(audits, courses, instructors);
    private User user(int id, String role) { User u = new User("Test", "t@example.com", "hash", role, "active"); u.setId(id); return u; }
    private Course course(User owner) { Course c = new Course(); c.setId(5); c.setInstructor(owner); return c; }
    @Test void auditValidatesRequiredInputs() {
        User owner = user(1,"instructor"); Course c = course(owner);
        assertThrows(IllegalArgumentException.class, () -> service.recordAudit(null,owner,"EDIT","title","a","b"));
        assertThrows(IllegalArgumentException.class, () -> service.recordAudit(c,null,"EDIT","title","a","b"));
        verifyNoInteractions(audits);
    }
    @Test void auditDefaultsAndTrimsActionAndSerializesMaps() {
        User owner = user(1,"instructor"); Course c = course(owner);
        when(audits.save(any(CourseAudit.class))).thenAnswer(i -> i.getArgument(0));
        assertEquals("COURSE_MODIFICATION", service.recordAudit(c,owner,null,"title","a","b").getActionType());
        assertEquals("COURSE_MODIFICATION", service.recordAudit(c,owner,"  ","title","a","b").getActionType());
        var result = service.recordAudit(c,owner," EDIT ","title",Map.of("title","old"),Map.of());
        assertEquals("EDIT", result.getActionType());
        assertEquals("{\"title\":\"old\"}",result.getPreviousValues());
        assertEquals("{}",result.getNewValues());
        assertEquals("{}", service.recordAudit(c,owner,"EDIT","title",(Map<String,?>)null, Map.of()).getPreviousValues());
    }
    @Test void missingUserCourseAndIdAreRejected() {
        User owner = user(1,"instructor");
        assertThrows(InvalidCredentialsException.class, () -> service.getAuditsForCourse(null,5));
        assertThrows(IllegalArgumentException.class, () -> service.getAuditsForCourse(owner,null));
        when(courses.findById(5)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getAuditsForCourse(owner,5));
    }
    @Test void ownerAdminAndCoInstructorCanReadButStrangerCannot() {
        User owner = user(1,"instructor"); Course c = course(owner);
        when(courses.findById(5)).thenReturn(Optional.of(c));
        when(audits.findByCourseIdOrderByCreatedAtDesc(5)).thenReturn(List.of(new CourseAudit(c,owner,"EDIT","title","a","b")));
        when(instructors.existsByCourseIdAndInstructorId(5,3)).thenReturn(true);
        assertEquals("EDIT",service.getAuditsForCourse(owner,5).get(0).getActionType());
        assertEquals(1,service.getAuditsForCourse(user(2,"admin"),5).size());
        assertEquals(1,service.getAuditsForCourse(user(3,"instructor"),5).size());
        assertThrows(AccessDeniedException.class, () -> service.getAuditsForCourse(user(4,"student"),5));
        c.setInstructor(null);
        assertThrows(AccessDeniedException.class, () -> new CourseAuditService(audits,courses).getAuditsForCourse(owner,5));
    }
}
