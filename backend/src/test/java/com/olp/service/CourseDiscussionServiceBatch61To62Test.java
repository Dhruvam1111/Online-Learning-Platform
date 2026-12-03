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

class CourseDiscussionServiceBatch61To62Test {
    private final CourseDiscussionRepository threads=mock(CourseDiscussionRepository.class);
    private final CourseRepository courses=mock(CourseRepository.class);
    private final EnrollmentRepository enrollments=mock(EnrollmentRepository.class);
    private final CourseDiscussionService service=new CourseDiscussionService(threads,mock(DiscussionReplyRepository.class),mock(CourseDiscussionReplyRepository.class),mock(DiscussionModerationLogRepository.class),courses,mock(CourseInstructorRepository.class),mock(LectureRepository.class),enrollments,mock(UserRepository.class),mock(NotificationService.class));
    private User user(String role) { User u=new User(); u.setId(1); u.setRole(role); return u; }
    @Test void instructorAndAllCategoryUseUnfilteredQuery() {
        Course c=new Course(); when(courses.findById(3)).thenReturn(Optional.of(c));
        when(threads.findByCourseIdOrderByCreatedAtDesc(3)).thenReturn(List.of());
        for(String category: Arrays.asList(null," ","ALL")) assertTrue(service.getDiscussions(user("instructor"),3,category).isEmpty());
        verify(threads,times(3)).findByCourseIdOrderByCreatedAtDesc(3);
        verifyNoInteractions(enrollments);
    }
    @Test void unenrolledStudentCanReadPublishedCourse() {
        Course c=new Course(); c.setStatus(CourseStatus.PUBLISHED);
        when(courses.findById(3)).thenReturn(Optional.of(c));
        when(threads.findByCourseIdAndCategory(3,"GENERAL")).thenReturn(List.of());
        assertTrue(service.getDiscussions(user("student"),3,"general ").isEmpty());
        verify(threads).findByCourseIdAndCategory(3,"GENERAL");
    }
    @Test void missingCoursePreventsCreation() {
        when(courses.findById(3)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,()->service.createDiscussion(user("student"),3,new CourseDiscussionRequest("Title","Text",null,null)));
        verifyNoInteractions(threads);
    }
    @Test void nullAndBlankDiscussionFieldsRejected() {
        User u=user("student");
        assertThrows(IllegalArgumentException.class,()->service.createDiscussion(u,3,null));
        assertThrows(IllegalArgumentException.class,()->service.createDiscussion(u,3,new CourseDiscussionRequest(null,"Text",null,null)));
        assertThrows(IllegalArgumentException.class,()->service.createDiscussion(u,3,new CourseDiscussionRequest("Title"," ",null,null)));
        verifyNoInteractions(courses,threads);
    }
    @Test void anonymousReplyAndUpvoteRejected() {
        assertThrows(InvalidCredentialsException.class,()->service.replyToDiscussion(null,3,new DiscussionReplyRequest("Text")));
        assertThrows(InvalidCredentialsException.class,()->service.upvoteDiscussion(null,3));
        verifyNoInteractions(threads);
    }
    @Test void missingThreadAndInvalidReplyRejected() {
        User u=user("student");
        assertThrows(IllegalArgumentException.class,()->service.replyToDiscussion(u,3,null));
        assertThrows(IllegalArgumentException.class,()->service.replyToDiscussion(u,3,new DiscussionReplyRequest(null)));
        when(threads.findById(3)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,()->service.replyToDiscussion(u,3,new DiscussionReplyRequest("Text")));
        assertThrows(ResourceNotFoundException.class,()->service.upvoteDiscussion(u,3));
    }
}
