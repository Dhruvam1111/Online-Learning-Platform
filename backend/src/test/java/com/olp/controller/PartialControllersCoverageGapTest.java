package com.olp.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.repository.LectureNotesDocumentRepository;
import com.olp.repository.AiLectureSynthesisRepository;
import com.olp.repository.LessonRepository;
import com.olp.repository.QuestionRepository;
import com.olp.repository.UserRepository;
import com.olp.service.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PartialControllersCoverageGapTest {

    @TempDir
    Path tempDir;

    private Authentication authFor(User user) {
        return new TestingAuthenticationToken(user, null);
    }

    @Test
    void certificateControllerDownloadPdf() {
        CourseCompletionService completion = mock(CourseCompletionService.class);
        CertificatePdfService pdf = mock(CertificatePdfService.class);
        CertificateController ctrl = new CertificateController(completion, pdf);

        CertificateResponse cert = new CertificateResponse();
        cert.setCertificateCode("CERT-123");
        when(completion.verifyCertificate("CERT-123")).thenReturn(cert);
        when(pdf.renderCertificatePdf(cert)).thenReturn(new byte[]{1, 2, 3});

        ResponseEntity<byte[]> resp = ctrl.downloadCertificatePdf("CERT-123");
        assertEquals(HttpStatus.OK, resp.getStatusCode());
        assertEquals(MediaType.APPLICATION_PDF, resp.getHeaders().getContentType());
        assertArrayEquals(new byte[]{1, 2, 3}, resp.getBody());
    }

    @Test
    void bookmarkAndCourseProgressUnauthenticatedBranches() {
        BookmarkController bm = new BookmarkController(mock(BookmarkService.class));
        assertThrows(ResponseStatusException.class, () -> bm.addBookmark(1, null));

        CourseProgressController cp = new CourseProgressController(mock(CourseProgressService.class));
        assertThrows(ResponseStatusException.class, () -> cp.completeLecture(1, 2, null));
    }

    @Test
    void studentQuizAdaptiveEndpoints() {
        QuizAttemptService attemptSvc = mock(QuizAttemptService.class);
        AdaptiveQuizService adaptiveSvc = mock(AdaptiveQuizService.class);
        User student = new User();
        Authentication auth = authFor(student);
        when(attemptSvc.resolveUser(auth)).thenReturn(student);

        StudentQuizController ctrl = new StudentQuizController(attemptSvc);
        ctrl.setAdaptiveQuizService(adaptiveSvc);
        when(adaptiveSvc.getNextQuestion(student, 10)).thenReturn(null);
        when(adaptiveSvc.submitAnswer(eq(student), eq(10), any())).thenReturn(null);
        when(adaptiveSvc.completeSession(student, 10)).thenReturn(null);

        assertEquals(HttpStatus.OK, ctrl.getNextAdaptiveQuestion(10, auth).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.submitAdaptiveAnswer(10, new AdaptiveAnswerRequest(), auth).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.completeAdaptiveSession(10, auth).getStatusCode());
    }

    @Test
    void adminControllerRoleEndpoints() {
        AdminService adminSvc = mock(AdminService.class);
        AdminController ctrl = new AdminController(adminSvc);
        when(adminSvc.getAdminRoleAssignments()).thenReturn(List.of());
        when(adminSvc.assignAdminRole(any(), isNull())).thenReturn(null);

        assertEquals(HttpStatus.OK, ctrl.getAdminRoleAssignments().getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.assignAdminRole(new AdminRoleAssignRequest(), null).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.assignAdminRole(new AdminRoleAssignRequest(), new TestingAuthenticationToken("str", null)).getStatusCode());
    }

    @Test
    void supplementaryMaterialDownloadableBranches() {
        SupplementaryMaterialService svc = mock(SupplementaryMaterialService.class);
        User user = new User();
        Authentication auth = authFor(user);
        when(svc.resolveUser(auth)).thenReturn(user);
        when(svc.updateDownloadableStatus(eq(user), eq(1), anyBoolean())).thenReturn(null);

        SupplementaryMaterialController ctrl = new SupplementaryMaterialController(svc);
        UpdateDownloadableRequest emptyReq = new UpdateDownloadableRequest();
        assertEquals(HttpStatus.OK, ctrl.updateDownloadableStatus(1, null, emptyReq, auth).getStatusCode());
    }

    @Test
    void aiUsageControllerMissingLimitThrows() {
        AiUsageController ctrl = new AiUsageController(mock(AiQuotaAndByokService.class));
        User admin = new User();
        assertThrows(IllegalArgumentException.class, () -> ctrl.overrideQuota(authFor(admin), 5, Map.of()));
    }

    @Test
    void instructorLectureMismatchedQueryUserIdBranches() {
        InstructorLectureService svc = mock(InstructorLectureService.class);
        User user = new User();
        user.setId(10);
        Authentication auth = authFor(user);
        when(svc.resolveUser(auth)).thenReturn(user);

        InstructorLectureController ctrl = new InstructorLectureController(svc);
        assertThrows(AccessDeniedException.class, () -> ctrl.reorderLectures(1, new ReorderLecturesRequest(), auth, 99, 10));
        assertThrows(AccessDeniedException.class, () -> ctrl.reorderLectures(1, new ReorderLecturesRequest(), auth, 10, 99));
        assertThrows(AccessDeniedException.class, () -> ctrl.deleteLecture(1, 2, auth, 99, 10));
        assertThrows(AccessDeniedException.class, () -> ctrl.deleteLecture(1, 2, auth, 10, 99));
        assertThrows(AccessDeniedException.class, () -> ctrl.createLecture(1, new CreateLectureRequest(), auth, 99, 10));
        assertThrows(AccessDeniedException.class, () -> ctrl.createLecture(1, new CreateLectureRequest(), auth, 10, 99));
    }

    @Test
    void userControllerSingleArgConstructorAndCompliance() {
        UserService userSvc = mock(UserService.class);
        UserController noCompliance = new UserController(userSvc);
        User u = new User();
        Authentication auth = authFor(u);

        assertThrows(IllegalStateException.class, () -> noCompliance.exportMyData(auth));
        assertThrows(IllegalStateException.class, () -> noCompliance.eraseMyAccount(auth, "Bearer x", new AccountErasureRequest()));

        UserDataComplianceService complianceSvc = mock(UserDataComplianceService.class);
        UserController withCompliance = new UserController(userSvc, complianceSvc);
        when(complianceSvc.exportUserData(u)).thenReturn(null);
        when(complianceSvc.eraseUserAccount(u, "pw", "Bearer x")).thenReturn(Map.of("erased", true));

        assertEquals(HttpStatus.OK, withCompliance.exportMyData(auth).getStatusCode());
        AccountErasureRequest req = new AccountErasureRequest();
        req.setPassword("pw");
        assertEquals(HttpStatus.OK, withCompliance.eraseMyAccount(auth, "Bearer x", req).getStatusCode());
    }

    @Test
    void questionControllerSubtopicEndpoints() {
        QuestionService qSvc = mock(QuestionService.class);
        SubtopicService subSvc = mock(SubtopicService.class);
        QuestionController ctrl = new QuestionController(qSvc);
        ctrl.setSubtopicService(subSvc);

        when(subSvc.getCourseSubtopics(1)).thenReturn(List.of());
        when(subSvc.createSubtopic(eq(1), any())).thenReturn(null);
        when(subSvc.assignQuestionSubtopics(eq(2), any())).thenReturn(List.of());
        when(subSvc.backfillFromLegacyTags(1)).thenReturn(3);
        when(subSvc.suggestAutoTagsForQuestion(1, 2)).thenReturn(List.of());
        when(subSvc.getCourseMasteryHeatmap(1)).thenReturn(List.of());

        assertEquals(HttpStatus.OK, ctrl.getCourseSubtopics(1).getStatusCode());
        assertEquals(HttpStatus.CREATED, ctrl.createCourseSubtopic(1, new SubtopicRequest()).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.assignQuestionSubtopics(2, new QuestionSubtopicAssignmentRequest()).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.backfillLegacySubtopics(1).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.autoTagQuestion(1, 2).getStatusCode());
        assertEquals(HttpStatus.OK, ctrl.getMasteryHeatmap(1).getStatusCode());
    }

    @Test
    void instructorCourseControllerRemainingBranches() {
        InstructorCourseService svc = mock(InstructorCourseService.class);
        User user = new User();
        user.setId(5);
        Authentication auth = authFor(user);
        when(svc.resolveUser(auth)).thenReturn(user);

        InstructorCourseController ctrl = new InstructorCourseController(svc);

        assertThrows(AccessDeniedException.class, () -> ctrl.getMyCourses(auth, null, null, 0, 10, 5, 99));
        assertThrows(AccessDeniedException.class, () -> ctrl.getMyCourses(auth, null, null, 0, 10, 99, 5));

        when(svc.saveDraft(user, null)).thenReturn(new CourseResponse());
        assertEquals(HttpStatus.CREATED, ctrl.saveDraft(auth, null).getStatusCode());

        DeleteCourseRequest emptyDelete = new DeleteCourseRequest();
        assertEquals(HttpStatus.OK, ctrl.deleteCourse(auth, 1, null, null, emptyDelete).getStatusCode());
        verify(svc).deleteCourse(user, 1);

        DeleteCourseRequest reasonOnlyDelete = new DeleteCourseRequest();
        reasonOnlyDelete.setReason("duplicate");
        assertEquals(HttpStatus.OK, ctrl.deleteCourse(auth, 1, null, null, reasonOnlyDelete).getStatusCode());
        verify(svc).deleteCourse(user, 1, null, "duplicate");

        assertEquals(HttpStatus.OK, ctrl.deleteCourse(auth, 1, true, null, emptyDelete).getStatusCode());
        verify(svc).deleteCourse(user, 1, true, null);

        when(svc.submitCourseForReview(eq(user), eq(1), any())).thenReturn(new CourseSubmissionResponse());
        assertEquals(HttpStatus.OK, ctrl.submitCourse(auth, 1, null).getStatusCode());

        when(svc.resubmitCourse(eq(user), eq(1), any())).thenReturn(new CourseSubmissionResponse());
        assertEquals(HttpStatus.OK, ctrl.resubmitCourse(auth, 1, null).getStatusCode());
    }

    @Test
    void instructorProfileServeImageResourceWebpBranch() {
        InstructorProfileService svc = mock(InstructorProfileService.class);
        InstructorProfileController ctrl = new InstructorProfileController(svc);

        Resource webp = new ByteArrayResource(new byte[]{1}) {
            @Override public String getFilename() { return "avatar.webp"; }
        };
        @SuppressWarnings("unchecked")
        ResponseEntity<Resource> resp = (ResponseEntity<Resource>) ReflectionTestUtils.invokeMethod(ctrl, "serveImageResource", webp);
        assertEquals(MediaType.parseMediaType("image/webp"), resp.getHeaders().getContentType());

        Resource png = new ByteArrayResource(new byte[]{1}) {
            @Override public String getFilename() { return "avatar.png"; }
        };
        @SuppressWarnings("unchecked")
        ResponseEntity<Resource> pngResp = (ResponseEntity<Resource>) ReflectionTestUtils.invokeMethod(ctrl, "serveImageResource", png);
        assertEquals(MediaType.IMAGE_PNG, pngResp.getHeaders().getContentType());
    }

    @Test
    void aiLectureSynthesisControllerRemainingBranches() throws Exception {
        LectureNotesDocumentRepository notesRepo = mock(LectureNotesDocumentRepository.class);
        AiLectureSynthesisRepository synthRepo = mock(AiLectureSynthesisRepository.class);
        LessonRepository lessonRepo = mock(LessonRepository.class);
        QuestionRepository qRepo = mock(QuestionRepository.class);
        UserRepository userRepo = mock(UserRepository.class);
        LectureDocumentTextExtractor extractor = mock(LectureDocumentTextExtractor.class);
        LlmOrchestrationService llm = mock(LlmOrchestrationService.class);
        ObjectMapper mapper = new ObjectMapper();

        AiLectureSynthesisController ctrl = new AiLectureSynthesisController(
                llm, extractor, notesRepo, synthRepo, lessonRepo, userRepo, qRepo, mapper);
        ReflectionTestUtils.setField(ctrl, "uploadBaseDir", tempDir.toString());

        User user = new User();
        user.setId(1);
        user.setEmail("inst@test.com");
        Authentication auth = new TestingAuthenticationToken(user, null);

        Lesson lesson = new Lesson();
        lesson.setId(10);
        lesson.setTitle("Intro");
        when(lessonRepo.findById(10)).thenReturn(Optional.of(lesson));
        when(extractor.extract(any(), any())).thenReturn(new LectureDocumentTextExtractor.ExtractionResult("text", 1, "EXTRACTED"));
        when(notesRepo.save(any())).thenAnswer(i -> i.getArgument(0));

        MultipartFile nullNameAndTypeFile = new MultipartFile() {
            @Override public String getName() { return "file"; }
            @Override public String getOriginalFilename() { return null; }
            @Override public String getContentType() { return null; }
            @Override public boolean isEmpty() { return false; }
            @Override public long getSize() { return 2; }
            @Override public byte[] getBytes() { return new byte[]{1, 2}; }
            @Override public InputStream getInputStream() { return new ByteArrayInputStream(new byte[]{1, 2}); }
            @Override public void transferTo(File dest) {}
        };
        assertEquals(HttpStatus.CREATED, ctrl.uploadNotesDocument(10, nullNameAndTypeFile, auth).getStatusCode());

        // Cover exportQuestionsToBank when lesson is null and quizQuestionsJson is empty/blank vs populated
        AiLectureSynthesis synth = new AiLectureSynthesis();
        synth.setId(99);
        synth.setLessonId(10);
        synth.setInstructorId(1);
        synth.setQuizQuestionsJson(" ");
        when(synthRepo.findById(99)).thenReturn(Optional.of(synth));
        when(synthRepo.save(any())).thenAnswer(i -> i.getArgument(0));
        when(llm.mapToResponse(any(), anyString())).thenReturn(null);

        AiSynthesisPublishRequest pubReq = new AiSynthesisPublishRequest();
        pubReq.setExportQuestionsToQuestionBank(true);
        assertEquals(HttpStatus.OK, ctrl.publishSynthesis(99, pubReq, auth).getStatusCode());

        // Cover exportQuestionsToBank when quizQuestionsJson is null
        synth.setQuizQuestionsJson(null);
        assertEquals(HttpStatus.OK, ctrl.publishSynthesis(99, pubReq, auth).getStatusCode());

        // Now with quizQuestionsJson populated and lesson missing
        synth.setLessonId(999);
        synth.setQuizQuestionsJson("[{\"questionText\":\"Q1\",\"questionType\":\"MULTIPLE_CHOICE\",\"options\":[\"A\",\"B\"],\"correctAnswers\":[\"A\"],\"explanation\":\"exp\",\"bloomLevel\":null}]");
        when(lessonRepo.findById(999)).thenReturn(Optional.empty());
        assertEquals(HttpStatus.OK, ctrl.publishSynthesis(99, pubReq, auth).getStatusCode());

        // Now with lesson + section + module present and explicit targetTopicTag
        Course course = new Course();
        CourseModule mod = new CourseModule();
        mod.setCourse(course);
        CourseSection sec = new CourseSection();
        sec.setModule(mod);
        lesson.setSection(sec);
        synth.setLessonId(10);
        pubReq.setTargetTopicTag("CustomTopic");
        assertEquals(HttpStatus.OK, ctrl.publishSynthesis(99, pubReq, auth).getStatusCode());
    }
}
