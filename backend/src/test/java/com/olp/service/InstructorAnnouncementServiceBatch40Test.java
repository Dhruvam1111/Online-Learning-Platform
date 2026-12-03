package com.olp.service;
import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.repository.*;
import com.olp.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InstructorAnnouncementServiceBatch40Test {
    private final CourseAnnouncementRepository announcements = mock(CourseAnnouncementRepository.class);
    private final CourseRepository courses = mock(CourseRepository.class);
    private final CourseInstructorRepository instructors = mock(CourseInstructorRepository.class);
    private final EnrollmentRepository enroll = mock(EnrollmentRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final NotificationService notifications = mock(NotificationService.class);
    private final InstructorAnnouncementService service = new InstructorAnnouncementService(announcements,courses,instructors,enroll,users,notifications);
    private User user(int id) { User u = new User(); u.setId(id); u.setName("Instructor"); return u; }
    private Course course() { Course c = new Course(); c.setId(10); c.setInstructor(user(1)); c.setTitle("Course"); return c; }
    @Test void createChecksMissingInstructorAndBlankFields() {
        when(courses.findById(10)).thenReturn(Optional.of(course()));
        when(users.findById(1)).thenReturn(Optional.empty(),Optional.of(user(1)));
        assertThrows(ResourceNotFoundException.class, () -> service.createAnnouncement(1,10,new AnnouncementRequest("Title","Body")));
        for (AnnouncementRequest r : Arrays.asList(null,new AnnouncementRequest(null,"Body"),new AnnouncementRequest(" ","Body"),new AnnouncementRequest("Title",null),new AnnouncementRequest("Title"," "))) {
            assertThrows(IllegalArgumentException.class, () -> service.createAnnouncement(1,10,r));
        }
        verifyNoInteractions(announcements,notifications);
    }
    @Test void publicListingRequiresExistingCourse() {
        when(courses.existsById(10)).thenReturn(false,true);
        assertThrows(ResourceNotFoundException.class, () -> service.getCourseAnnouncementsPublic(10));
        when(announcements.findByCourseIdOrderByCreatedAtDesc(10)).thenReturn(List.of(new CourseAnnouncement(course(),user(1),"Title","Body")));
        assertEquals("Title",service.getCourseAnnouncementsPublic(10).get(0).getTitle());
    }
    @Test void coInstructorCanListAndUnassociatedUserCannot() {
        Course c = course(); c.setInstructor(null);
        when(courses.findById(10)).thenReturn(Optional.of(c));
        when(instructors.existsByCourseIdAndInstructorId(10,2)).thenReturn(true);
        when(announcements.findByCourseIdOrderByCreatedAtDesc(10)).thenReturn(List.of());
        assertTrue(service.getCourseAnnouncementsForInstructor(2,10).isEmpty());
        assertThrows(AccessDeniedException.class, () -> service.getCourseAnnouncementsForInstructor(3,10));
        assertThrows(ResourceNotFoundException.class, () -> service.getCourseAnnouncementsForInstructor(2,11));
    }
    @Test void updateValidatesAndTrimsFields() {
        Course c = course(); CourseAnnouncement a = new CourseAnnouncement(c,user(1),"Old","Old body");
        when(courses.findById(10)).thenReturn(Optional.of(c));
        when(announcements.findByIdAndCourseId(7,10)).thenReturn(Optional.of(a));
        when(announcements.save(any(CourseAnnouncement.class))).thenAnswer(i -> i.getArgument(0));
        for (AnnouncementRequest r : Arrays.asList(null,new AnnouncementRequest(null,"Body"),new AnnouncementRequest(" ","Body"),new AnnouncementRequest("Title",null),new AnnouncementRequest("Title"," "))) {
            assertThrows(IllegalArgumentException.class, () -> service.updateAnnouncement(1,10,7,r));
        }
        var result = service.updateAnnouncement(1,10,7,new AnnouncementRequest(" New "," Body "));
        assertEquals("New",result.getTitle()); assertEquals("Body",result.getContent());
        verify(announcements).save(a);
    }
    @Test void updateAndDeleteRejectMissingAnnouncement() {
        when(courses.findById(10)).thenReturn(Optional.of(course()));
        assertThrows(ResourceNotFoundException.class, () -> service.updateAnnouncement(1,10,7,new AnnouncementRequest("Title","Body")));
        assertThrows(ResourceNotFoundException.class, () -> service.deleteAnnouncement(1,10,7));
        verify(announcements,never()).delete(any());
    }
    @Test void deletesExistingAnnouncement() {
        Course c = course(); CourseAnnouncement a = new CourseAnnouncement(c,user(1),"Title","Body");
        when(courses.findById(10)).thenReturn(Optional.of(c));
        when(announcements.findByIdAndCourseId(7,10)).thenReturn(Optional.of(a));
        service.deleteAnnouncement(1,10,7); verify(announcements).delete(a);
    }
}
