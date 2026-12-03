package com.olp.service;
import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CourseAnnouncementServiceBatch40Test {
    private final CourseAnnouncementRepository announcements = mock(CourseAnnouncementRepository.class);
    private final CourseRepository courses = mock(CourseRepository.class);
    private final EnrollmentRepository enroll = mock(EnrollmentRepository.class);
    private final CourseInstructorRepository instructors = mock(CourseInstructorRepository.class);
    private final CourseAnnouncementService service = new CourseAnnouncementService(announcements,courses,enroll,instructors);
    private User user(int id,String role) { User u = new User(); u.setId(id); u.setRole(role); return u; }
    private Course course(CourseStatus status) { Course c = new Course(); c.setId(10); c.setInstructor(user(1,"instructor")); c.setStatus(status); c.setTitle("Course"); return c; }
    @Test void rejectsMissingIdentityAndMissingRecords() {
        User u = user(2,"student");
        assertThrows(InvalidCredentialsException.class, () -> service.getCourseAnnouncements(null,10));
        assertThrows(InvalidCredentialsException.class, () -> service.getAnnouncementById(null,7));
        assertThrows(InvalidCredentialsException.class, () -> service.createAnnouncement(null,10,new CourseAnnouncementRequest("T","B",false)));
        assertThrows(ResourceNotFoundException.class, () -> service.getCourseAnnouncements(u,10));
        assertThrows(ResourceNotFoundException.class, () -> service.getAnnouncementById(u,7));
        assertThrows(ResourceNotFoundException.class, () -> service.createAnnouncement(u,10,new CourseAnnouncementRequest("T","B",false)));
    }
    @Test void studentAccessRequiresEnrollmentOrPublishedCourse() {
        User u = user(2,"student"); Course c = course(CourseStatus.DRAFT);
        CourseAnnouncement a = new CourseAnnouncement(c,c.getInstructor(),"Title","Body");
        when(courses.findById(10)).thenReturn(Optional.of(c));
        when(announcements.findById(7)).thenReturn(Optional.of(a));
        when(announcements.findByCourseIdOrderByPinnedAndDate(10)).thenReturn(List.of(a));
        assertThrows(AccessDeniedException.class, () -> service.getCourseAnnouncements(u,10));
        assertThrows(AccessDeniedException.class, () -> service.getAnnouncementById(u,7));
        c.setStatus(CourseStatus.PUBLISHED);
        assertEquals("Title",service.getAnnouncementById(u,7).getTitle());
        assertEquals(1,service.getCourseAnnouncements(u,10).size());
        c.setStatus(CourseStatus.DRAFT); when(enroll.existsByStudentIdAndCourseId(2,10)).thenReturn(true);
        assertEquals("Title",service.getAnnouncementById(u,7).getTitle());
        assertEquals(1,service.getCourseAnnouncements(u,10).size());
        assertEquals("Title",service.getAnnouncementById(c.getInstructor(),7).getTitle());
    }
    @Test void invalidCreateFieldsFailBeforeRepositoryAccess() {
        User u = user(1,"instructor");
        for (CourseAnnouncementRequest r : Arrays.asList(null,new CourseAnnouncementRequest(null,"B",false),new CourseAnnouncementRequest(" ","B",false),new CourseAnnouncementRequest("T",null,false),new CourseAnnouncementRequest("T"," ",false))) {
            assertThrows(IllegalArgumentException.class, () -> service.createAnnouncement(u,10,r));
        }
        verifyNoInteractions(courses,announcements);
    }
    @Test void createsAndBroadcastsForAssociatedInstructor() {
        Course c = course(CourseStatus.PUBLISHED); User co = user(2,"instructor");
        when(courses.findById(10)).thenReturn(Optional.of(c));
        when(instructors.existsByCourseIdAndInstructorId(10,2)).thenReturn(true);
        when(announcements.save(any(CourseAnnouncement.class))).thenAnswer(i -> { CourseAnnouncement a = i.getArgument(0); a.setId(7); return a; });
        StudentNotificationService notify = mock(StudentNotificationService.class); service.setStudentNotificationService(notify);
        var result = service.createAnnouncement(co,10,new CourseAnnouncementRequest(" Title "," Body ",true));
        assertEquals("Title",result.getTitle()); assertEquals("Body",result.getContent()); assertTrue(result.getIsPinned());
        verify(notify).notifyEnrolledStudents(c,"ANNOUNCEMENT","New Announcement: Title","Body",7,"/courses/10/announcements");
    }
    @Test void adminAndOwnerCanCreateWithoutAssociationRepository() {
        Course c = course(CourseStatus.DRAFT); when(courses.findById(10)).thenReturn(Optional.of(c));
        when(announcements.save(any(CourseAnnouncement.class))).thenAnswer(i -> i.getArgument(0));
        CourseAnnouncementService withoutRepo = new CourseAnnouncementService(announcements,courses,enroll,null);
        CourseAnnouncementRequest req = new CourseAnnouncementRequest("T","B",false);
        assertThrows(AccessDeniedException.class, () -> withoutRepo.createAnnouncement(user(2,"instructor"),10,req));
        assertEquals("T",withoutRepo.createAnnouncement(user(1,"instructor"),10,req).getTitle());
        assertEquals("T",withoutRepo.createAnnouncement(user(3,"admin"),10,req).getTitle());
    }
}
