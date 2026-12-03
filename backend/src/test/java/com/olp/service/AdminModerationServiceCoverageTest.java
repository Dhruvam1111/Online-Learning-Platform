package com.olp.service;

import com.olp.dto.ContentReportRequest;
import com.olp.dto.ContentReportResponse;
import com.olp.dto.ModerationActionRequest;
import com.olp.dto.NotificationPayload;
import com.olp.entity.*;
import com.olp.exception.ResourceNotFoundException;
import com.olp.repository.*;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AdminModerationServiceCoverageTest {

    private final ContentReportRepository reportRepo = mock(ContentReportRepository.class);
    private final CourseRepository courseRepo = mock(CourseRepository.class);
    private final CourseDiscussionRepository discussionRepo = mock(CourseDiscussionRepository.class);
    private final DiscussionReplyRepository replyRepo = mock(DiscussionReplyRepository.class);
    private final ReviewRepository reviewRepo = mock(ReviewRepository.class);
    private final UserRepository userRepo = mock(UserRepository.class);
    private final NotificationService notifSvc = mock(NotificationService.class);
    private final AdminAuditService auditSvc = mock(AdminAuditService.class);

    private AdminModerationService fullService() {
        return new AdminModerationService(reportRepo, courseRepo, discussionRepo, replyRepo,
                reviewRepo, userRepo, notifSvc, auditSvc);
    }

    private AdminModerationService minimalService() {
        return new AdminModerationService(reportRepo, courseRepo, discussionRepo, replyRepo,
                reviewRepo, userRepo, null, null);
    }

    @Test
    void reportContentQueueAndDetailsCoverAllTargetsAndSeverities() {
        AdminModerationService svc = fullService();
        User reporter = new User();
        reporter.setId(1);
        User author = new User();
        author.setId(2);
        author.setName("Author");

        assertThrows(IllegalArgumentException.class, () -> svc.reportContent(null, new ContentReportRequest()));
        assertThrows(IllegalArgumentException.class, () -> svc.reportContent(reporter, null));
        ContentReportRequest missingFields = new ContentReportRequest();
        missingFields.setTargetId(1);
        assertThrows(IllegalArgumentException.class, () -> svc.reportContent(reporter, missingFields));

        ContentReportRequest badTarget = new ContentReportRequest();
        badTarget.setTargetType("VIDEO");
        badTarget.setTargetId(1);
        badTarget.setReason("Spam");
        assertThrows(IllegalArgumentException.class, () -> svc.reportContent(reporter, badTarget));

        ContentReportRequest badSev = new ContentReportRequest();
        badSev.setTargetType("COURSE");
        badSev.setTargetId(1);
        badSev.setReason("Spam");
        badSev.setSeverity("EXTREME");
        assertThrows(IllegalArgumentException.class, () -> svc.reportContent(reporter, badSev));

        when(reportRepo.save(any())).thenAnswer(i -> i.getArgument(0));

        // COURSE
        Course c = new Course();
        c.setTitle("C1");
        c.setInstructor(author);
        when(courseRepo.findById(1)).thenReturn(Optional.of(c));
        ContentReportRequest reqCourse = new ContentReportRequest();
        reqCourse.setTargetType("COURSE");
        reqCourse.setTargetId(1);
        reqCourse.setReason("Spam");
        reqCourse.setSeverity("CRITICAL");
        assertEquals("CRITICAL", svc.reportContent(reporter, reqCourse).getSeverity());

        // DISCUSSION
        CourseDiscussion d = new CourseDiscussion();
        d.setTitle("D1");
        d.setStudent(author);
        when(discussionRepo.findById(2)).thenReturn(Optional.of(d));
        ContentReportRequest reqDisc = new ContentReportRequest();
        reqDisc.setTargetType("DISCUSSION");
        reqDisc.setTargetId(2);
        reqDisc.setReason("Abuse");
        reqDisc.setSeverity("HIGH");
        assertEquals("HIGH", svc.reportContent(reporter, reqDisc).getSeverity());

        // DISCUSSION_REPLY
        DiscussionReply dr = new DiscussionReply();
        dr.setContent("R1");
        dr.setUser(author);
        when(replyRepo.findById(3)).thenReturn(Optional.of(dr));
        ContentReportRequest reqReply = new ContentReportRequest();
        reqReply.setTargetType("discussion-reply");
        reqReply.setTargetId(3);
        reqReply.setReason("Offensive");
        reqReply.setSeverity("LOW");
        assertEquals("LOW", svc.reportContent(reporter, reqReply).getSeverity());

        // REVIEW
        Review rev = new Review();
        rev.setComment("Rev1");
        rev.setStudentId(2);
        when(reviewRepo.findById(4)).thenReturn(Optional.of(rev));
        when(userRepo.findById(2)).thenReturn(Optional.of(author));
        ContentReportRequest reqRev = new ContentReportRequest();
        reqRev.setTargetType("REVIEW");
        reqRev.setTargetId(4);
        reqRev.setReason("Fake");
        assertEquals("MEDIUM", svc.reportContent(reporter, reqRev).getSeverity());

        // Queue & details
        when(reportRepo.findQueuePrioritized("PENDING", null, null)).thenReturn(List.of());
        assertTrue(svc.getModerationQueue(null, " ", null).isEmpty());
        when(reportRepo.findQueuePrioritized("REMOVED", "COURSE", "HIGH")).thenReturn(List.of());
        assertTrue(svc.getModerationQueue("removed", "course", "high").isEmpty());

        when(reportRepo.findById(99)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> svc.getReportDetails(99));
        ContentReport cr = new ContentReport("COURSE", 1, null, null, "Spam", "HIGH", 3);
        when(reportRepo.findById(5)).thenReturn(Optional.of(cr));
        assertNotNull(svc.getReportDetails(5));
    }

    @Test
    void moderateContentCoversRemoveEditDismissForAllTargets() {
        AdminModerationService svc = fullService();
        AdminModerationService min = minimalService();
        User admin = new User();
        User author = new User();
        author.setId(2);

        assertThrows(IllegalArgumentException.class, () -> svc.moderateContent(admin, 1, null));
        ModerationActionRequest badAct = new ModerationActionRequest();
        badAct.setAction("BAN");
        assertThrows(IllegalArgumentException.class, () -> svc.moderateContent(admin, 1, badAct));

        when(reportRepo.findById(99)).thenReturn(Optional.empty());
        ModerationActionRequest dismiss = new ModerationActionRequest();
        dismiss.setAction("DISMISS");
        assertThrows(ResourceNotFoundException.class, () -> svc.moderateContent(admin, 99, dismiss));

        when(reportRepo.save(any())).thenAnswer(i -> i.getArgument(0));

        // DISMISS
        ContentReport rCourse = new ContentReport("COURSE", 1, author, admin, "r", "HIGH", 3);
        when(reportRepo.findById(1)).thenReturn(Optional.of(rCourse));
        assertEquals("DISMISSED", svc.moderateContent(admin, 1, dismiss).getStatus());

        // REMOVE all 4 targets
        Course c = new Course();
        when(courseRepo.findById(1)).thenReturn(Optional.of(c));
        CourseDiscussion d = new CourseDiscussion();
        when(discussionRepo.findById(2)).thenReturn(Optional.of(d));
        DiscussionReply dr = new DiscussionReply();
        when(replyRepo.findById(3)).thenReturn(Optional.of(dr));
        Review rev = new Review();
        when(reviewRepo.findById(4)).thenReturn(Optional.of(rev));

        ModerationActionRequest remove = new ModerationActionRequest();
        remove.setAction("REMOVE");
        remove.setReason("Violation");
        assertEquals("REMOVED", svc.moderateContent(admin, 1, remove).getStatus());
        verify(notifSvc).notify(eq(author), eq("CONTENT_MODERATION"), any(NotificationPayload.class));

        when(reportRepo.findById(2)).thenReturn(Optional.of(new ContentReport("DISCUSSION", 2, null, admin, "r", "LOW", 1)));
        assertEquals("REMOVED", min.moderateContent(admin, 2, remove).getStatus());
        when(reportRepo.findById(3)).thenReturn(Optional.of(new ContentReport("DISCUSSION_REPLY", 3, author, admin, "r", "LOW", 1)));
        assertEquals("REMOVED", min.moderateContent(admin, 3, remove).getStatus());
        when(reportRepo.findById(4)).thenReturn(Optional.of(new ContentReport("REVIEW", 4, author, admin, "r", "LOW", 1)));
        assertEquals("REMOVED", min.moderateContent(admin, 4, remove).getStatus());

        // EDIT validation + all 4 targets
        ModerationActionRequest emptyEdit = new ModerationActionRequest();
        emptyEdit.setAction("EDIT");
        assertThrows(IllegalArgumentException.class, () -> svc.moderateContent(admin, 1, emptyEdit));

        ModerationActionRequest edit = new ModerationActionRequest();
        edit.setAction("EDIT");
        edit.setEditedTitle("Clean Title");
        edit.setEditedContent("Clean Content");
        assertEquals("EDITED", svc.moderateContent(admin, 1, edit).getStatus());
        assertEquals("EDITED", min.moderateContent(admin, 2, edit).getStatus());
        assertEquals("EDITED", min.moderateContent(admin, 3, edit).getStatus());
        assertEquals("EDITED", min.moderateContent(admin, 4, edit).getStatus());

        // Missing target entities in resolveAuthor, applyRemoval, applyEdit (covers all 12 lambda$ methods)
        when(courseRepo.findById(404)).thenReturn(Optional.empty());
        when(discussionRepo.findById(404)).thenReturn(Optional.empty());
        when(replyRepo.findById(404)).thenReturn(Optional.empty());
        when(reviewRepo.findById(404)).thenReturn(Optional.empty());

        for (String targetType : List.of("COURSE", "DISCUSSION", "DISCUSSION_REPLY", "REVIEW")) {
            ContentReportRequest missingReq = new ContentReportRequest();
            missingReq.setTargetType(targetType);
            missingReq.setTargetId(404);
            missingReq.setReason("Spam");
            assertThrows(ResourceNotFoundException.class, () -> svc.reportContent(author, missingReq));

            when(reportRepo.findById(404)).thenReturn(Optional.of(new ContentReport(targetType, 404, author, admin, "r", "LOW", 1)));
            assertThrows(ResourceNotFoundException.class, () -> min.moderateContent(admin, 404, remove));
            assertThrows(ResourceNotFoundException.class, () -> min.moderateContent(admin, 404, edit));
        }
    }
}
