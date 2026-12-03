package com.olp.service;

import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.exception.ResourceNotFoundException;
import com.olp.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CourseDiscussionServiceCoverageTest {

    private final CourseDiscussionRepository discussionRepo = mock(CourseDiscussionRepository.class);
    private final DiscussionReplyRepository legacyReplyRepo = mock(DiscussionReplyRepository.class);
    private final CourseDiscussionReplyRepository replyRepo = mock(CourseDiscussionReplyRepository.class);
    private final DiscussionModerationLogRepository modLogRepo = mock(DiscussionModerationLogRepository.class);
    private final CourseRepository courseRepo = mock(CourseRepository.class);
    private final CourseInstructorRepository ciRepo = mock(CourseInstructorRepository.class);
    private final LectureRepository lectureRepo = mock(LectureRepository.class);
    private final EnrollmentRepository enrollmentRepo = mock(EnrollmentRepository.class);
    private final UserRepository userRepo = mock(UserRepository.class);
    private final NotificationService notifSvc = mock(NotificationService.class);

    private CourseDiscussionService service() {
        return new CourseDiscussionService(
                discussionRepo, legacyReplyRepo, replyRepo, modLogRepo,
                courseRepo, ciRepo, lectureRepo, enrollmentRepo, userRepo, notifSvc);
    }

    private User user(int id, String role, String name) {
        User u = new User();
        u.setId(id);
        u.setRole(role);
        u.setName(name);
        return u;
    }

    private Course course(int id, User instructor) {
        Course c = new Course();
        c.setId(id);
        c.setTitle("Algorithms");
        c.setInstructor(instructor);
        return c;
    }

    @Test
    void createQuestionCoversValidationOwnershipLectureAndNotifications() {
        CourseDiscussionService svc = service();
        User instructor = user(1, "instructor", "Prof");
        User student = user(2, "student", "Stu");
        User admin = user(3, "ADMIN", "Admin");
        Course c = course(10, instructor);

        assertThrows(IllegalArgumentException.class, () -> svc.createQuestion(null, new DiscussionQuestionRequest(), student));
        assertThrows(IllegalArgumentException.class, () -> svc.createQuestion(10, null, student));
        DiscussionQuestionRequest noTitle = new DiscussionQuestionRequest();
        noTitle.setTitle("  ");
        assertThrows(IllegalArgumentException.class, () -> svc.createQuestion(10, noTitle, student));
        DiscussionQuestionRequest noBody = new DiscussionQuestionRequest();
        noBody.setTitle("Q");
        noBody.setBody("  ");
        assertThrows(IllegalArgumentException.class, () -> svc.createQuestion(10, noBody, student));

        DiscussionQuestionRequest valid = new DiscussionQuestionRequest();
        valid.setTitle("Q1");
        valid.setBody("Body1");

        when(courseRepo.findById(99)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> svc.createQuestion(99, valid, student));

        when(courseRepo.findById(10)).thenReturn(Optional.of(c));
        assertThrows(AccessDeniedException.class, () -> svc.createQuestion(10, valid, null));
        when(enrollmentRepo.existsByStudentIdAndCourseId(2, 10)).thenReturn(false);
        assertThrows(AccessDeniedException.class, () -> svc.createQuestion(10, valid, student));

        // Enrolled student + lecture missing
        when(enrollmentRepo.existsByStudentIdAndCourseId(2, 10)).thenReturn(true);
        valid.setLectureId(77);
        when(lectureRepo.findById(77)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> svc.createQuestion(10, valid, student));

        // Enrolled student + lecture found + notifies instructor
        Lecture lec = new Lecture();
        lec.setId(77);
        when(lectureRepo.findById(77)).thenReturn(Optional.of(lec));
        when(discussionRepo.save(any())).thenAnswer(i -> {
            CourseDiscussion d = i.getArgument(0);
            d.setId(100);
            return d;
        });
        assertNotNull(svc.createQuestion(10, valid, student));
        verify(notifSvc).notify(eq(instructor), eq("DISCUSSION_QUESTION"), any(NotificationPayload.class));

        // Instructor asks own question (no self-notification) + no lectureId
        valid.setLectureId(null);
        assertNotNull(svc.createQuestion(10, valid, instructor));
        // Admin asks question on course with null instructor
        Course noInst = course(11, null);
        when(courseRepo.findById(11)).thenReturn(Optional.of(noInst));
        assertNotNull(svc.createQuestion(11, valid, admin));
    }

    @Test
    void getDiscussionsForInstructorAndViewerAndThread() {
        CourseDiscussionService svc = service();
        User instructor = user(1, "instructor", "Prof");
        User coInstructor = user(4, "instructor", "CoProf");
        User student = user(2, "student", "Stu");
        Course c = course(10, instructor);

        assertThrows(IllegalArgumentException.class, () -> svc.getCourseDiscussionsForInstructor(null, false, null, instructor));
        assertThrows(AccessDeniedException.class, () -> svc.getCourseDiscussionsForInstructor(10, false, null, null));
        when(courseRepo.findById(99)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> svc.getCourseDiscussionsForInstructor(99, false, null, instructor));
        when(courseRepo.findById(10)).thenReturn(Optional.of(c));
        when(ciRepo.existsByCourseIdAndInstructorId(10, 2)).thenReturn(false);
        assertThrows(AccessDeniedException.class, () -> svc.getCourseDiscussionsForInstructor(10, false, null, student));

        // Co-instructor via courseInstructorRepository
        when(ciRepo.existsByCourseIdAndInstructorId(10, 4)).thenReturn(true);
        CourseDiscussion d1 = new CourseDiscussion();
        d1.setId(100);
        d1.setCourse(c);
        d1.setAuthor(student);
        CourseDiscussionReply r1 = new CourseDiscussionReply();
        r1.setId(200);
        r1.setDiscussion(d1);
        r1.setAuthor(instructor);

        when(discussionRepo.findUnansweredByCourseIdAndLectureIdForInstructor(10, 5)).thenReturn(List.of(d1));
        when(replyRepo.findAllByDiscussionIdsForInstructor(List.of(100))).thenReturn(List.of(r1));
        assertEquals(1, svc.getCourseDiscussionsForInstructor(10, true, 5, coInstructor).size());

        when(discussionRepo.findByCourseIdAndLectureIdForInstructor(10, 5)).thenReturn(List.of());
        assertTrue(svc.getCourseDiscussionsForInstructor(10, false, 5, instructor).isEmpty());

        when(discussionRepo.findUnansweredByCourseIdForInstructor(10)).thenReturn(List.of());
        assertTrue(svc.getCourseDiscussionsForInstructor(10, true, null, instructor).isEmpty());

        when(discussionRepo.findAllByCourseIdForInstructor(10)).thenReturn(List.of(d1));
        assertEquals(1, svc.getCourseDiscussionsForInstructor(10, false, null, instructor).size());

        // Viewer
        assertThrows(IllegalArgumentException.class, () -> svc.getCourseDiscussionsForViewer(null, false, student));
        when(courseRepo.findById(99)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> svc.getCourseDiscussionsForViewer(99, false, student));

        when(enrollmentRepo.existsByStudentIdAndCourseId(2, 10)).thenReturn(true);
        when(discussionRepo.findVisibleUnansweredByCourseId(10)).thenReturn(List.of());
        assertTrue(svc.getCourseDiscussionsForViewer(10, true, student).isEmpty());

        when(discussionRepo.findVisibleByCourseId(10)).thenReturn(List.of(d1));
        when(replyRepo.findVisibleByDiscussionIds(List.of(100))).thenReturn(List.of(r1));
        assertEquals(1, svc.getCourseDiscussionsForViewer(10, false, student).size());

        // Thread
        when(discussionRepo.findByIdWithDetails(999)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> svc.getDiscussionThread(999, student));

        when(discussionRepo.findByIdWithDetails(100)).thenReturn(Optional.of(d1));
        d1.setHidden(true);
        assertThrows(ResourceNotFoundException.class, () -> svc.getDiscussionThread(100, student));
        d1.setHidden(false);
        d1.setDeleted(true);
        assertThrows(ResourceNotFoundException.class, () -> svc.getDiscussionThread(100, student));
        assertNotNull(svc.getDiscussionThread(100, instructor));

        d1.setDeleted(false);
        when(replyRepo.findVisibleByDiscussionId(100)).thenReturn(List.of(r1));
        assertNotNull(svc.getDiscussionThread(100, student));
    }

    @Test
    void addReplyAndTogglesCoverAllBranches() {
        CourseDiscussionService svc = service();
        User instructor = user(1, "instructor", "Prof");
        User student = user(2, "student", "Stu");
        Course c = course(10, instructor);

        assertThrows(IllegalArgumentException.class, () -> svc.addReply(null, new DiscussionReplyRequest(), student));
        assertThrows(IllegalArgumentException.class, () -> svc.addReply(100, null, student));
        DiscussionReplyRequest blankReply = new DiscussionReplyRequest();
        blankReply.setBody("  ");
        assertThrows(IllegalArgumentException.class, () -> svc.addReply(100, blankReply, student));

        DiscussionReplyRequest validReply = new DiscussionReplyRequest();
        validReply.setBody("Answer");
        validReply.setOfficialAnswer(true);

        when(discussionRepo.findByIdWithDetails(999)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> svc.addReply(999, validReply, student));

        CourseDiscussion d = new CourseDiscussion();
        d.setId(100);
        d.setCourse(c);
        d.setAuthor(student);
        d.setDeleted(true);
        when(discussionRepo.findByIdWithDetails(100)).thenReturn(Optional.of(d));
        when(enrollmentRepo.existsByStudentIdAndCourseId(2, 10)).thenReturn(true);
        assertThrows(IllegalArgumentException.class, () -> svc.addReply(100, validReply, student));

        d.setDeleted(false);
        when(courseRepo.findById(10)).thenReturn(Optional.of(c));
        when(replyRepo.save(any())).thenAnswer(i -> {
            CourseDiscussionReply r = i.getArgument(0);
            r.setId(201);
            return r;
        });

        // Student reply
        svc.addReply(100, validReply, student);
        // Instructor reply marks answered & notifies student
        d.setAnswered(false);
        svc.addReply(100, validReply, instructor);
        verify(discussionRepo).save(d);
        verify(notifSvc).notify(eq(student), eq("DISCUSSION_REPLY"), any(NotificationPayload.class));

        // Instructor reply when already answered & author is null
        d.setAnswered(true);
        d.setAuthor(null);
        svc.addReply(100, validReply, instructor);

        // Toggles
        when(discussionRepo.save(any())).thenAnswer(i -> i.getArgument(0));
        when(replyRepo.findAllByDiscussionIdForInstructor(100)).thenReturn(List.of());
        assertThrows(ResourceNotFoundException.class, () -> svc.toggleAnswered(999, true, instructor));
        assertTrue(svc.toggleAnswered(100, true, instructor).isAnswered());
        assertFalse(svc.toggleAnswered(100, null, instructor).isAnswered());

        assertThrows(ResourceNotFoundException.class, () -> svc.togglePinned(999, true, instructor));
        assertTrue(svc.togglePinned(100, true, instructor).isPinned());
        assertFalse(svc.togglePinned(100, null, instructor).isPinned());

        CourseDiscussionReply existingReply = new CourseDiscussionReply();
        existingReply.setId(201);
        existingReply.setDiscussion(d);
        existingReply.setAuthor(instructor);
        when(replyRepo.findByIdWithDetails(999)).thenReturn(Optional.empty());
        when(replyRepo.findByIdWithDetails(201)).thenReturn(Optional.of(existingReply));

        assertThrows(ResourceNotFoundException.class, () -> svc.toggleOfficialAnswer(999, true, instructor));
        d.setAnswered(false);
        assertTrue(svc.toggleOfficialAnswer(201, true, instructor).isOfficialAnswer());
        assertFalse(svc.toggleOfficialAnswer(201, null, instructor).isOfficialAnswer());
    }

    @Test
    void moderateDiscussionAndReplyAndLogsCoverAllActionsAndBranches() {
        CourseDiscussionService svc = service();
        User instructor = user(1, "instructor", "Prof");
        User student = user(2, "student", "Stu");
        User admin = user(3, "ADMIN", "Admin");
        Course c = course(10, instructor);

        CourseDiscussion d = new CourseDiscussion();
        d.setId(100);
        d.setCourse(c);
        d.setAuthor(student);
        d.setTitle("Old T");
        d.setBody("Old B");

        CourseDiscussionReply r = new CourseDiscussionReply();
        r.setId(200);
        r.setDiscussion(d);
        r.setAuthor(student);
        r.setBody("Old Reply");

        when(courseRepo.findById(10)).thenReturn(Optional.of(c));
        when(discussionRepo.findByIdWithDetails(100)).thenReturn(Optional.of(d));
        when(discussionRepo.findByIdWithDetails(999)).thenReturn(Optional.empty());
        when(discussionRepo.save(any())).thenAnswer(i -> i.getArgument(0));
        when(replyRepo.findByIdWithDetails(200)).thenReturn(Optional.of(r));
        when(replyRepo.findByIdWithDetails(999)).thenReturn(Optional.empty());
        when(replyRepo.save(any())).thenAnswer(i -> i.getArgument(0));
        when(replyRepo.findAllByDiscussionIdForInstructor(100)).thenReturn(List.of(r));
        when(userRepo.findAllByRoleIgnoreCase("ADMIN")).thenReturn(List.of(admin));

        // Validation errors
        assertThrows(IllegalArgumentException.class, () -> svc.moderateDiscussion(null, new DiscussionModerationRequest(), instructor));
        assertThrows(IllegalArgumentException.class, () -> svc.moderateDiscussion(100, null, instructor));
        DiscussionModerationRequest noReason = new DiscussionModerationRequest();
        noReason.setAction("HIDE");
        assertThrows(IllegalArgumentException.class, () -> svc.moderateDiscussion(100, noReason, instructor));
        DiscussionModerationRequest valid = new DiscussionModerationRequest();
        valid.setAction("HIDE");
        valid.setReason("Spam");
        assertThrows(ResourceNotFoundException.class, () -> svc.moderateDiscussion(999, valid, instructor));

        // HIDE, UNHIDE, RESTORE, DELETE, EDIT (fail + pass), ESCALATE, invalid
        svc.moderateDiscussion(100, valid, instructor);
        valid.setAction("UNHIDE");
        svc.moderateDiscussion(100, valid, instructor);
        valid.setAction("RESTORE");
        svc.moderateDiscussion(100, valid, instructor);
        valid.setAction("DELETE");
        svc.moderateDiscussion(100, valid, instructor);

        valid.setAction("EDIT");
        assertThrows(IllegalArgumentException.class, () -> svc.moderateDiscussion(100, valid, instructor));
        valid.setUpdatedTitle("New T");
        valid.setUpdatedBody("New B");
        valid.setEscalateToAdmin(true);
        svc.moderateDiscussion(100, valid, instructor);

        valid.setAction("ESCALATE");
        valid.setEscalateToAdmin(false);
        svc.moderateDiscussion(100, valid, instructor);

        valid.setAction("UNKNOWN");
        assertThrows(IllegalArgumentException.class, () -> svc.moderateDiscussion(100, valid, instructor));

        // moderateReply
        assertThrows(IllegalArgumentException.class, () -> svc.moderateReply(null, valid, instructor));
        valid.setAction("HIDE");
        assertThrows(ResourceNotFoundException.class, () -> svc.moderateReply(999, valid, instructor));

        svc.moderateReply(200, valid, instructor);
        valid.setAction("RESTORE");
        svc.moderateReply(200, valid, instructor);
        valid.setAction("DELETE");
        svc.moderateReply(200, valid, instructor);

        valid.setAction("EDIT");
        valid.setUpdatedBody(" ");
        assertThrows(IllegalArgumentException.class, () -> svc.moderateReply(200, valid, instructor));
        valid.setUpdatedBody("Edited Reply");
        valid.setEscalateToAdmin(true);
        svc.moderateReply(200, valid, instructor);

        valid.setAction("ESCALATE");
        valid.setEscalateToAdmin(false);
        svc.moderateReply(200, valid, instructor);

        valid.setAction("BAD");
        assertThrows(IllegalArgumentException.class, () -> svc.moderateReply(200, valid, instructor));

        // Logs
        when(modLogRepo.findByCourseIdOrderByCreatedAtDesc(10)).thenReturn(List.of());
        assertTrue(svc.getCourseModerationLogs(10, instructor).isEmpty());

        assertThrows(AccessDeniedException.class, () -> svc.getAdminEscalatedLogs(null));
        assertThrows(AccessDeniedException.class, () -> svc.getAdminEscalatedLogs(student));
        when(modLogRepo.findEscalatedLogsOrderByCreatedAtDesc()).thenReturn(List.of());
        assertTrue(svc.getAdminEscalatedLogs(admin).isEmpty());

        // Cover author == null, admins == empty, and null notificationService/userRepository
        d.setAuthor(null);
        when(userRepo.findAllByRoleIgnoreCase("ADMIN")).thenReturn(List.of());
        valid.setAction("ESCALATE");
        svc.moderateDiscussion(100, valid, instructor);

        CourseDiscussionService noNotif = new CourseDiscussionService(
                discussionRepo, legacyReplyRepo, replyRepo, modLogRepo,
                courseRepo, ciRepo, lectureRepo, enrollmentRepo, null, null);
        noNotif.moderateDiscussion(100, valid, instructor);
    }
}
