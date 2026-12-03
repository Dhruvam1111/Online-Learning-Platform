package com.olp.service;

import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.exception.ResourceNotFoundException;
import com.olp.repository.*;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AdminCommunicationServiceCoverageTest {

    private final NotificationTemplateRepository templateRepo = mock(NotificationTemplateRepository.class);
    private final PlatformAnnouncementRepository announcementRepo = mock(PlatformAnnouncementRepository.class);
    private final UserRepository userRepo = mock(UserRepository.class);
    private final EnrollmentRepository enrollmentRepo = mock(EnrollmentRepository.class);
    private final NotificationService notifSvc = mock(NotificationService.class);
    private final AdminAuditService auditSvc = mock(AdminAuditService.class);
    private final User actor = new User();

    private AdminCommunicationService fullService() {
        return new AdminCommunicationService(templateRepo, announcementRepo, userRepo, enrollmentRepo, notifSvc, auditSvc);
    }

    private AdminCommunicationService minimalService() {
        return new AdminCommunicationService(templateRepo, announcementRepo, userRepo, null, null, null);
    }

    @Test
    void templatesListGetUpsertAndPreviewCoverAllBranches() {
        AdminCommunicationService svc = fullService();
        AdminCommunicationService min = minimalService();

        NotificationTemplate t = new NotificationTemplate("WELCOME", "Welcome", "BOTH",
                "Hi {{name}}", "Body {{name}}", "name", true, actor);
        when(templateRepo.findAllByOrderByTemplateKeyAsc()).thenReturn(List.of(t));
        assertEquals(1, svc.listTemplates().size());

        assertThrows(IllegalArgumentException.class, () -> svc.getTemplate(null));
        assertThrows(IllegalArgumentException.class, () -> svc.getTemplate("  "));
        when(templateRepo.findByTemplateKey("MISSING")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> svc.getTemplate("missing"));

        when(templateRepo.findByTemplateKey("WELCOME")).thenReturn(Optional.of(t));
        assertEquals("WELCOME", svc.getTemplate(" welcome ").getTemplateKey());

        assertThrows(IllegalArgumentException.class, () -> svc.upsertTemplate(actor, "k", null));
        NotificationTemplateRequest noSubj = new NotificationTemplateRequest();
        noSubj.setSubject(" ");
        assertThrows(IllegalArgumentException.class, () -> svc.upsertTemplate(actor, "k", noSubj));
        NotificationTemplateRequest noBody = new NotificationTemplateRequest();
        noBody.setSubject("Subj");
        noBody.setBodyTemplate(" ");
        assertThrows(IllegalArgumentException.class, () -> svc.upsertTemplate(actor, "k", noBody));
        NotificationTemplateRequest badChan = new NotificationTemplateRequest();
        badChan.setSubject("Subj");
        badChan.setBodyTemplate("Body");
        badChan.setChannel("SMS");
        assertThrows(IllegalArgumentException.class, () -> svc.upsertTemplate(actor, "k", badChan));

        NotificationTemplateRequest valid = new NotificationTemplateRequest();
        valid.setSubject("Hello {{name}}");
        valid.setBodyTemplate("Body");
        valid.setName("Custom Name");
        valid.setPlaceholders("name");
        valid.setActive(false);
        when(templateRepo.findByTemplateKey("NEW_KEY")).thenReturn(Optional.empty());
        when(templateRepo.save(any())).thenAnswer(i -> i.getArgument(0));
        assertEquals("Custom Name", svc.upsertTemplate(actor, "new-key", valid).getName());

        NotificationTemplateRequest defaults = new NotificationTemplateRequest();
        defaults.setSubject("S");
        defaults.setBodyTemplate("B");
        assertEquals("NEW_KEY", min.upsertTemplate(actor, "new key", defaults).getName());

        // Preview
        when(templateRepo.findByTemplateKey("MISSING")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> svc.renderTemplatePreview("missing", null));

        Map<String, String> vars = new HashMap<>();
        vars.put("name", "Alice");
        vars.put(null, "ignored");
        vars.put("nullVal", null);
        assertEquals("Hi Alice", svc.renderTemplatePreview("welcome", vars).get("subject"));
        assertEquals("Hi {{name}}", svc.renderTemplatePreview("welcome", null).get("subject"));
        assertEquals("Hi {{name}}", svc.renderTemplatePreview("welcome", Map.of()).get("subject"));
    }

    @Test
    void announcementsListAndBroadcastCoverAllSegmentsAndBranches() {
        AdminCommunicationService svc = fullService();
        AdminCommunicationService min = minimalService();

        PlatformAnnouncement pa = new PlatformAnnouncement();
        pa.setTitle("T");
        pa.setContent("C");
        pa.setTargetSegment("ALL");
        when(announcementRepo.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(pa));
        assertEquals(1, svc.listAnnouncements().size());

        assertThrows(IllegalArgumentException.class, () -> svc.broadcastAnnouncement(actor, null));
        PlatformAnnouncementRequest noTitle = new PlatformAnnouncementRequest();
        noTitle.setTitle(" ");
        assertThrows(IllegalArgumentException.class, () -> svc.broadcastAnnouncement(actor, noTitle));
        PlatformAnnouncementRequest noContent = new PlatformAnnouncementRequest();
        noContent.setTitle("T");
        noContent.setContent(" ");
        assertThrows(IllegalArgumentException.class, () -> svc.broadcastAnnouncement(actor, noContent));

        PlatformAnnouncementRequest badSeg = new PlatformAnnouncementRequest();
        badSeg.setTitle("T");
        badSeg.setContent("C");
        badSeg.setTargetSegment("VIP");
        assertThrows(IllegalArgumentException.class, () -> svc.broadcastAnnouncement(actor, badSeg));

        PlatformAnnouncementRequest courseNoId = new PlatformAnnouncementRequest();
        courseNoId.setTitle("T");
        courseNoId.setContent("C");
        courseNoId.setTargetSegment("COURSE");
        assertThrows(IllegalArgumentException.class, () -> svc.broadcastAnnouncement(actor, courseNoId));

        User stu = new User("S", "s@t.com", "h", "student", "active");
        User inst = new User("I", "i@t.com", "h", "instructor", "active");
        User adm = new User("A", "a@t.com", "h", "admin", "active");
        User sub = new User("Sub", "sub@t.com", "h", "sub_admin", "active");
        User del = new User("D", "d@t.com", "h", "student", "active");
        del.setDeleted(true);
        User susp = new User("Susp", "susp@t.com", "h", "student", "suspended");
        when(userRepo.findAll()).thenReturn(List.of(stu, inst, adm, sub, del, susp));
        when(announcementRepo.save(any())).thenAnswer(i -> i.getArgument(0));

        for (String seg : Arrays.asList(null, "ALL", "STUDENTS", "INSTRUCTORS", "ADMINS")) {
            PlatformAnnouncementRequest r = new PlatformAnnouncementRequest();
            r.setTitle("T");
            r.setContent("C");
            r.setTargetSegment(seg);
            r.setSendEmail(true);
            assertNotNull(svc.broadcastAnnouncement(actor, r));
        }

        // COURSE segment with null enrollmentRepo vs populated enrollmentRepo
        PlatformAnnouncementRequest courseReq = new PlatformAnnouncementRequest();
        courseReq.setTitle("T");
        courseReq.setContent("C");
        courseReq.setTargetSegment("COURSE");
        courseReq.setTargetCourseId(10);
        assertEquals(0, min.broadcastAnnouncement(actor, courseReq).getRecipientCount());

        Enrollment e1 = new Enrollment();
        e1.setStudent(stu);
        Enrollment e2 = new Enrollment();
        e2.setStudent(null);
        Enrollment e3 = new Enrollment();
        e3.setStudent(del);
        when(enrollmentRepo.findByCourseId(10)).thenReturn(List.of(e1, e2, e3));
        assertEquals(1, svc.broadcastAnnouncement(actor, courseReq).getRecipientCount());
    }
}
