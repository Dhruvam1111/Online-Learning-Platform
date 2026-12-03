package com.olp.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Collections;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.olp.dto.ContentReportRequest;
import com.olp.dto.ModerationActionRequest;
import com.olp.entity.ContentReport;
import com.olp.entity.Course;
import com.olp.entity.CourseDiscussion;
import com.olp.entity.DiscussionReply;
import com.olp.entity.Review;
import com.olp.entity.User;
import com.olp.repository.ContentReportRepository;
import com.olp.repository.CourseDiscussionRepository;
import com.olp.repository.CourseRepository;
import com.olp.repository.DiscussionReplyRepository;
import com.olp.repository.ReviewRepository;
import com.olp.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AdminModerationServiceBranchCoverageTest {

    @Mock private ContentReportRepository reportRepository;
    @Mock private CourseRepository courseRepository;
    @Mock private CourseDiscussionRepository discussionRepository;
    @Mock private DiscussionReplyRepository replyRepository;
    @Mock private ReviewRepository reviewRepository;
    @Mock private UserRepository userRepository;
    @Mock private NotificationService notificationService;
    @Mock private AdminAuditService adminAuditService;

    private AdminModerationService service;
    private User reporter;
    private User admin;

    @BeforeEach
    void setUp() {
        service = new AdminModerationService(
                reportRepository, courseRepository, discussionRepository, replyRepository,
                reviewRepository, userRepository, notificationService, adminAuditService
        );
        reporter = new User(); reporter.setId(10); reporter.setName("Rep");
        admin = new User(); admin.setId(1); admin.setName("Admin");

        when(reportRepository.save(any(ContentReport.class))).thenAnswer(inv -> {
            ContentReport r = inv.getArgument(0);
            if (r.getId() == null) r.setId(100);
            return r;
        });
    }

    @Test
    void reportAndQueue_validationAndBlankBranches() {
        ContentReportRequest req = new ContentReportRequest();
        assertThrows(IllegalArgumentException.class, () -> service.reportContent(reporter, null));
        assertThrows(IllegalArgumentException.class, () -> service.reportContent(reporter, req));
        req.setTargetId(1);
        assertThrows(IllegalArgumentException.class, () -> service.reportContent(reporter, req));
        req.setReason("   ");
        assertThrows(IllegalArgumentException.class, () -> service.reportContent(reporter, req));

        req.setReason("Spam");
        req.setTargetType("   ");
        assertThrows(IllegalArgumentException.class, () -> service.reportContent(reporter, req));
        req.setTargetType(null);
        assertThrows(IllegalArgumentException.class, () -> service.reportContent(reporter, req));

        Course c = new Course(); c.setId(1); c.setTitle("C1");
        when(courseRepository.findById(1)).thenReturn(Optional.of(c));
        req.setTargetType("COURSE");
        req.setSeverity("   ");
        assertEquals("MEDIUM", service.reportContent(reporter, req).getSeverity());

        when(reportRepository.findQueuePrioritized("PENDING", null, null)).thenReturn(Collections.emptyList());
        assertTrue(service.getModerationQueue("   ", "   ", "   ").isEmpty());
    }

    @Test
    void moderateContent_allEditAndRemoveBranches() {
        ContentReport report = new ContentReport("COURSE", 1, null, reporter, "Spam", "LOW", 1);
        report.setId(50);
        when(reportRepository.findById(50)).thenReturn(Optional.of(report));

        assertThrows(IllegalArgumentException.class, () -> service.moderateContent(admin, 50, null));
        ModerationActionRequest badAct = new ModerationActionRequest();
        assertThrows(IllegalArgumentException.class, () -> service.moderateContent(admin, 50, badAct));
        badAct.setAction("   ");
        assertThrows(IllegalArgumentException.class, () -> service.moderateContent(admin, 50, badAct));

        // EDIT validation: null/blank title & content
        ModerationActionRequest editBad = new ModerationActionRequest();
        editBad.setAction("EDIT");
        editBad.setEditedTitle("   ");
        editBad.setEditedContent("   ");
        assertThrows(IllegalArgumentException.class, () -> service.moderateContent(admin, 50, editBad));
        editBad.setEditedTitle(null);
        assertThrows(IllegalArgumentException.class, () -> service.moderateContent(admin, 50, editBad));

        // EDIT on COURSE: title only, then content only, with blank reason & null author
        Course c = new Course(); c.setId(1); c.setTitle("Old");
        when(courseRepository.findById(1)).thenReturn(Optional.of(c));
        ModerationActionRequest editTitleOnly = new ModerationActionRequest();
        editTitleOnly.setAction("EDIT");
        editTitleOnly.setReason("   ");
        editTitleOnly.setEditedTitle("New Title");
        editTitleOnly.setEditedContent("   ");
        assertEquals("EDITED", service.moderateContent(admin, 50, editTitleOnly).getStatus());

        ModerationActionRequest editContentOnly = new ModerationActionRequest();
        editContentOnly.setAction("EDIT");
        editContentOnly.setEditedTitle("   ");
        editContentOnly.setEditedContent("New Desc");
        assertEquals("EDITED", service.moderateContent(admin, 50, editContentOnly).getStatus());

        // EDIT on DISCUSSION: title only, then content only
        report.setTargetType("DISCUSSION");
        CourseDiscussion disc = new CourseDiscussion(); disc.setId(1); disc.setTitle("D");
        when(discussionRepository.findById(1)).thenReturn(Optional.of(disc));
        service.moderateContent(admin, 50, editTitleOnly);
        service.moderateContent(admin, 50, editContentOnly);

        // EDIT on DISCUSSION_REPLY: title only (content blank) vs content present
        report.setTargetType("DISCUSSION_REPLY");
        DiscussionReply reply = new DiscussionReply(); reply.setId(1); reply.setContent("R");
        when(replyRepository.findById(1)).thenReturn(Optional.of(reply));
        service.moderateContent(admin, 50, editTitleOnly);
        service.moderateContent(admin, 50, editContentOnly);

        // EDIT on REVIEW: title only (content blank) vs content present
        report.setTargetType("REVIEW");
        Review rev = new Review(); rev.setId(1); rev.setComment("Rev");
        when(reviewRepository.findById(1)).thenReturn(Optional.of(rev));
        service.moderateContent(admin, 50, editTitleOnly);
        service.moderateContent(admin, 50, editContentOnly);
    }
}
