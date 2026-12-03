package com.olp.service;

import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.exception.*;
import com.olp.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InstructorProfileServiceBatch61To62Test {
    private final UserRepository users=mock(UserRepository.class);
    private final InstructorProfileRepository profiles=mock(InstructorProfileRepository.class);
    private final CourseRepository courses=mock(CourseRepository.class);
    private final InstructorProfileService service=new InstructorProfileService(users,profiles,courses);
    private User instructor() { User u=new User(); u.setId(1); u.setRole("instructor"); u.setName("Teacher"); return u; }
    @Test void anonymousProfileDenied() {
        assertThrows(InvalidCredentialsException.class,()->service.getProfile(null));
        assertThrows(InvalidCredentialsException.class,()->service.updateProfile(null,new UpdateInstructorProfileRequest()));
    }
    @Test void instructorIdAndUserIdCannotBeChanged() {
        User u=instructor(); UpdateInstructorProfileRequest r=new UpdateInstructorProfileRequest();
        r.setInstructorId(2); assertThrows(AccessDeniedException.class,()->service.updateProfile(u,r));
        r.setInstructorId(1); r.setUserId(2); assertThrows(AccessDeniedException.class,()->service.updateProfile(u,r));
        verifyNoInteractions(users,profiles);
    }
    @Test void missingUserAndInvalidNameRejected() {
        User u=instructor(); UpdateInstructorProfileRequest r=new UpdateInstructorProfileRequest();
        when(users.findById(1)).thenReturn(Optional.empty());
        assertThrows(InvalidCredentialsException.class,()->service.updateProfile(u,r));
        when(users.findById(1)).thenReturn(Optional.of(u));
        r.setName(" "); assertThrows(IllegalArgumentException.class,()->service.updateProfile(u,r));
        r.setName("a".repeat(101)); assertThrows(IllegalArgumentException.class,()->service.updateProfile(u,r));
        verify(users,never()).save(any());
    }
    @Test void excessiveProfileFieldsRejected() {
        User u=instructor(); when(users.findById(1)).thenReturn(Optional.of(u));
        when(profiles.findByInstructorId(1)).thenReturn(Optional.empty());
        for(UpdateInstructorProfileRequest r:List.of(new UpdateInstructorProfileRequest("a".repeat(1001),null,null),new UpdateInstructorProfileRequest(null,"a".repeat(1001),null),new UpdateInstructorProfileRequest(null,null,"a".repeat(5001))))
            assertThrows(IllegalArgumentException.class,()->service.updateProfile(u,r));
        verify(profiles,never()).save(any());
    }
    @Test void summaryForCourseChecksRepositoryAndInstructor() {
        assertThrows(IllegalArgumentException.class,()->service.getInstructorSummaryForCourse(null));
        InstructorProfileService withoutCourses=new InstructorProfileService(users,profiles);
        assertThrows(IllegalStateException.class,()->withoutCourses.getInstructorSummaryForCourse(2));
        when(courses.findById(2)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,()->service.getInstructorSummaryForCourse(2));
        when(courses.findById(2)).thenReturn(Optional.of(new Course()));
        assertThrows(ResourceNotFoundException.class,()->service.getInstructorSummaryForCourse(2));
    }
    @Test void summaryWithoutProfileStillReturnsInstructorIdentity() {
        User u=instructor(); Course c=mock(Course.class); when(c.getInstructor()).thenReturn(u);
        when(courses.findById(2)).thenReturn(Optional.of(c)); when(users.findById(1)).thenReturn(Optional.of(u));
        when(profiles.findByInstructorId(1)).thenReturn(Optional.empty());
        var result=service.getInstructorSummaryForCourse(2);
        assertEquals(1,result.getId()); assertEquals("Teacher",result.getName()); assertNull(result.getBio());
    }
}
