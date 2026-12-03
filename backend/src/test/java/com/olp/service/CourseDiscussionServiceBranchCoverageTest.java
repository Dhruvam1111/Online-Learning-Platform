package com.olp.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;

import com.olp.dto.CourseDiscussionRequest;
import com.olp.dto.DiscussionModerationRequest;
import com.olp.dto.DiscussionQuestionRequest;
import com.olp.dto.DiscussionReplyRequest;
import com.olp.entity.Course;
import com.olp.entity.CourseDiscussion;
import com.olp.entity.CourseDiscussionReply;
import com.olp.entity.CourseStatus;
import com.olp.entity.DiscussionReply;
import com.olp.entity.User;
import com.olp.repository.CourseDiscussionReplyRepository;
import com.olp.repository.CourseDiscussionRepository;
import com.olp.repository.CourseInstructorRepository;
import com.olp.repository.CourseRepository;
import com.olp.repository.DiscussionModerationLogRepository;
import com.olp.repository.DiscussionReplyRepository;
import com.olp.repository.EnrollmentRepository;
import com.olp.repository.LectureRepository;
import com.olp.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CourseDiscussionServiceBranchCoverageTest {

    @Mock private CourseDiscussionRepository discussionRepository;
    @Mock private DiscussionReplyRepository replyRepository;
    @Mock private CourseDiscussionReplyRepository courseDiscussionReplyRepository;
    @Mock private DiscussionModerationLogRepository moderationLogRepository;
    @Mock private CourseRepository courseRepository;
    @Mock private CourseInstructorRepository courseInstructorRepository;
    @Mock private LectureRepository lectureRepository;
    @Mock private EnrollmentRepository enrollmentRepository;
    @Mock private UserRepository userRepository;
    @Mock private NotificationService notificationService;
    @Mock private StudentNotificationService studentNotificationService;

    private CourseDiscussionService service;
    private CourseDiscussionService noNotifService;

    private User student;
    private User instructor;
    private User admin;
    private User coInstructor;
    private Course course;

    @BeforeEach
    void setUp() {
        service = new CourseDiscussionService(
                discussionRepository, replyRepository, courseDiscussionReplyRepository,
                moderationLogRepository, courseRepository, courseInstructorRepository,
                lectureRepository, enrollmentRepository, userRepository, notificationService);
        service.setStudentNotificationService(studentNotificationService);

        noNotifService = new CourseDiscussionService(
                discussionRepository, replyRepository, courseDiscussionReplyRepository,
                moderationLogRepository, courseRepository, courseInstructorRepository,
                lectureRepository, enrollmentRepository, null, null);

        student = new User("Student", "stu@olp.com", "pw", "student");
        student.setId(1);
        instructor = new User("Instructor", "inst@olp.com", "pw", "instructor");
        instructor.setId(2);
        admin = new User("Admin", "adm@olp.com", "pw", "ADMIN");
        admin.setId(3);
        coInstructor = new User("CoInst", "co@olp.com", "pw", "student");
        coInstructor.setId(4);

        course = new Course();
        course.setId(10);
        course.setTitle("Java");
        course.setStatus(CourseStatus.DRAFT);
        course.setInstructor(instructor);

        when(courseRepository.findById(10)).thenReturn(Optional.of(course));
        when(discussionRepository.save(any())).thenAnswer(i -> {
            CourseDiscussion d = i.getArgument(0);
            if (d.getId() == null) d.setId(50);
            return d;
        });
        when(replyRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(courseDiscussionReplyRepository.save(any())).thenAnswer(i -> {
            CourseDiscussionReply r = i.getArgument(0);
            if (r.getId() == null) r.setId(60);
            return r;
        });
    }

    @Test
    void studentDiscussionApis_allMissingBranches() {
        // getDiscussions: student not enrolled & DRAFT -> AccessDeniedException; PUBLISHED -> OK
        when(enrollmentRepository.existsByStudentIdAndCourseId(1, 10)).thenReturn(false);
        assertThrows(AccessDeniedException.class, () -> service.getDiscussions(student, 10, "ALL"));

        course.setStatus(CourseStatus.PUBLISHED);
        when(discussionRepository.findByCourseIdOrderByCreatedAtDesc(10)).thenReturn(List.of());
        assertTrue(service.getDiscussions(student, 10, "ALL").isEmpty());
        assertTrue(service.getDiscussions(student, 10, "   ").isEmpty());

        // createDiscussion: null/blank content & non-student role
        CourseDiscussionRequest req = new CourseDiscussionRequest();
        req.setTitle("Title");
        req.setContent(null);
        assertThrows(IllegalArgumentException.class, () -> service.createDiscussion(student, 10, req));
        req.setContent("  ");
        assertThrows(IllegalArgumentException.class, () -> service.createDiscussion(student, 10, req));

        req.setContent("Body");
        assertNotNull(service.createDiscussion(instructor, 10, req));

        // replyToDiscussion: co-instructor via courseInstructorRepository, primary owner, noNotifService, self-reply
        CourseDiscussion disc = new CourseDiscussion(course, student, "Q", "Body", "GENERAL", null);
        disc.setId(50);
        when(discussionRepository.findById(50)).thenReturn(Optional.of(disc));

        DiscussionReplyRequest rReq = new DiscussionReplyRequest();
        rReq.setContent("Ans");

        // co-instructor (role=student, in courseInstructorRepository)
        when(courseInstructorRepository.existsByCourseIdAndInstructorId(10, 4)).thenReturn(true);
        when(enrollmentRepository.existsByStudentIdAndCourseId(4, 10)).thenReturn(true);
        assertNotNull(service.replyToDiscussion(coInstructor, 50, rReq));

        // primary owner whose role isn't "instructor" (test course.getInstructor().getId().equals)
        User ownerWithOtherRole = new User("Owner", "inst@olp.com", "pw", "ADMIN");
        ownerWithOtherRole.setId(2);
        assertNotNull(service.replyToDiscussion(ownerWithOtherRole, 50, rReq));

        // instructor replying to own question -> skip studentNotificationService
        CourseDiscussion instDisc = new CourseDiscussion(course, instructor, "Q2", "Body", "GENERAL", null);
        instDisc.setId(51);
        when(discussionRepository.findById(51)).thenReturn(Optional.of(instDisc));
        assertNotNull(service.replyToDiscussion(instructor, 51, rReq));

        // noNotifService (studentNotificationService == null, courseInstructorRepository == null)
        assertNotNull(noNotifService.replyToDiscussion(instructor, 50, rReq));

        // upvoteDiscussion: null upvotes vs existing upvotes
        disc.setUpvotes(null);
        assertEquals(1, service.upvoteDiscussion(student, 50).getUpvotes());
        disc.setUpvotes(4);
        assertEquals(5, service.upvoteDiscussion(student, 50).getUpvotes());
    }

    @Test
    void createQuestionAndAddReply_allBranches() {
        when(enrollmentRepository.existsByStudentIdAndCourseId(1, 10)).thenReturn(true);

        // createQuestion validation
        assertThrows(IllegalArgumentException.class, () -> service.createQuestion(10, null, student));
        DiscussionQuestionRequest qReq = new DiscussionQuestionRequest();
        qReq.setTitle("   ");
        assertThrows(IllegalArgumentException.class, () -> service.createQuestion(10, qReq, student));
        qReq.setTitle("Valid");
        qReq.setBody(null);
        assertThrows(IllegalArgumentException.class, () -> service.createQuestion(10, qReq, student));
        qReq.setBody("   ");
        assertThrows(IllegalArgumentException.class, () -> service.createQuestion(10, qReq, student));

        // createQuestion: instructor == null, instructor == currentUser, notificationService == null
        qReq.setBody("Question body");
        course.setInstructor(null);
        assertNotNull(service.createQuestion(10, qReq, student));
        course.setInstructor(instructor);
        assertNotNull(service.createQuestion(10, qReq, instructor));
        assertNotNull(noNotifService.createQuestion(10, qReq, student));

        // addReply validation & branches
        CourseDiscussion disc = new CourseDiscussion();
        disc.setId(50);
        disc.setCourse(course);
        disc.setAuthor(student);
        disc.setTitle("Q");
        disc.setBody("Body");
        when(discussionRepository.findByIdWithDetails(50)).thenReturn(Optional.of(disc));

        assertThrows(IllegalArgumentException.class, () -> service.addReply(50, null, instructor));
        DiscussionReplyRequest rReq = new DiscussionReplyRequest();
        rReq.setBody(null);
        assertThrows(IllegalArgumentException.class, () -> service.addReply(50, rReq, instructor));
        rReq.setBody("   ");
        assertThrows(IllegalArgumentException.class, () -> service.addReply(50, rReq, instructor));

        // instructorReply + officialAnswer false/true, answered already true, questionAuthor null / self / noNotif
        rReq.setBody("Reply body");
        rReq.setOfficialAnswer(true);
        disc.setAnswered(true);
        assertNotNull(service.addReply(50, rReq, instructor));

        rReq.setOfficialAnswer(false);
        assertNotNull(service.addReply(50, rReq, instructor));

        disc.setAuthor(null);
        assertNotNull(service.addReply(50, rReq, instructor));

        disc.setAuthor(instructor);
        assertNotNull(service.addReply(50, rReq, instructor));

        disc.setAuthor(student);
        assertNotNull(noNotifService.addReply(50, rReq, instructor));
    }

    @Test
    void togglesAndModeration_allBranches() {
        CourseDiscussion disc = new CourseDiscussion();
        disc.setId(50);
        disc.setCourse(course);
        disc.setAuthor(student);
        disc.setTitle("Q");
        disc.setBody("Body");
        disc.setAnswered(false);
        disc.setPinned(false);
        when(discussionRepository.findByIdWithDetails(50)).thenReturn(Optional.of(disc));
        when(courseDiscussionReplyRepository.findAllByDiscussionIdForInstructor(50)).thenReturn(List.of());

        // toggleAnswered / togglePinned with explicit Boolean vs null
        assertTrue(service.toggleAnswered(50, null, instructor).isAnswered());
        assertFalse(service.toggleAnswered(50, false, instructor).isAnswered());
        assertTrue(service.togglePinned(50, null, instructor).isPinned());
        assertFalse(service.togglePinned(50, false, instructor).isPinned());

        // toggleOfficialAnswer with explicit Boolean vs null, discussion answered true vs false
        CourseDiscussionReply reply = new CourseDiscussionReply();
        reply.setId(60);
        reply.setDiscussion(disc);
        reply.setAuthor(student);
        reply.setOfficialAnswer(false);
        when(courseDiscussionReplyRepository.findByIdWithDetails(60)).thenReturn(Optional.of(reply));

        disc.setAnswered(true);
        assertTrue(service.toggleOfficialAnswer(60, null, instructor).isOfficialAnswer());
        assertFalse(service.toggleOfficialAnswer(60, false, instructor).isOfficialAnswer());
        disc.setAnswered(false);
        assertTrue(service.toggleOfficialAnswer(60, true, instructor).isOfficialAnswer());

        // validateModerationRequest null/blank branches
        assertThrows(IllegalArgumentException.class, () -> service.moderateDiscussion(50, null, instructor));
        DiscussionModerationRequest mReq = new DiscussionModerationRequest();
        mReq.setAction("   ");
        assertThrows(IllegalArgumentException.class, () -> service.moderateDiscussion(50, mReq, instructor));
        mReq.setAction("HIDE");
        mReq.setReason(null);
        assertThrows(IllegalArgumentException.class, () -> service.moderateDiscussion(50, mReq, instructor));
        mReq.setReason("   ");
        assertThrows(IllegalArgumentException.class, () -> service.moderateDiscussion(50, mReq, instructor));

        // moderateDiscussion EDIT branches (null title, blank title, null/blank body)
        mReq.setAction("EDIT");
        mReq.setReason("Cleanup");
        mReq.setUpdatedTitle(null);
        mReq.setUpdatedBody(null);
        assertThrows(IllegalArgumentException.class, () -> service.moderateDiscussion(50, mReq, instructor));
        mReq.setUpdatedTitle("   ");
        mReq.setUpdatedBody("   ");
        assertThrows(IllegalArgumentException.class, () -> service.moderateDiscussion(50, mReq, instructor));
        mReq.setUpdatedBody("New Body");
        assertNotNull(service.moderateDiscussion(50, mReq, instructor));

        // moderateDiscussion HIDE + escalateToAdmin=true, with admins empty vs null vs present
        mReq.setAction("HIDE");
        mReq.setEscalateToAdmin(true);
        when(userRepository.findAllByRoleIgnoreCase("ADMIN")).thenReturn(null);
        assertNotNull(service.moderateDiscussion(50, mReq, instructor));

        disc.setEscalatedToAdmin(false);
        when(userRepository.findAllByRoleIgnoreCase("ADMIN")).thenReturn(Collections.emptyList());
        assertNotNull(service.moderateDiscussion(50, mReq, instructor));

        // ESCALATE when already escalated & targetAuthor == null & author.getId() == null
        disc.setAuthor(new User("NoId", "n@olp.com", "pw", "student"));
        mReq.setAction("ESCALATE");
        when(userRepository.findAllByRoleIgnoreCase("ADMIN")).thenReturn(List.of(admin));
        assertNotNull(service.moderateDiscussion(50, mReq, instructor));

        disc.setAuthor(null);
        assertNotNull(noNotifService.moderateDiscussion(50, mReq, instructor));

        // moderateReply EDIT & escalate branches
        DiscussionModerationRequest rMod = new DiscussionModerationRequest();
        rMod.setAction("EDIT");
        rMod.setReason("Fix");
        rMod.setUpdatedBody(null);
        assertThrows(IllegalArgumentException.class, () -> service.moderateReply(60, rMod, instructor));
        rMod.setUpdatedBody("   ");
        assertThrows(IllegalArgumentException.class, () -> service.moderateReply(60, rMod, instructor));
        rMod.setUpdatedBody("Updated reply");
        assertNotNull(service.moderateReply(60, rMod, instructor));

        rMod.setAction("HIDE");
        rMod.setEscalateToAdmin(true);
        reply.setEscalatedToAdmin(false);
        assertNotNull(service.moderateReply(60, rMod, instructor));
        // Already escalated
        assertNotNull(service.moderateReply(60, rMod, instructor));

        // getCourseDiscussionsForInstructor with course.instructor == null & non-owner
        course.setInstructor(null);
        when(courseInstructorRepository.existsByCourseIdAndInstructorId(10, 1)).thenReturn(false);
        assertThrows(AccessDeniedException.class, () -> service.getCourseDiscussionsForInstructor(10, false, null, student));
        assertThrows(AccessDeniedException.class, () -> service.getCourseDiscussionsForInstructor(10, false, null, null));
    }
}
