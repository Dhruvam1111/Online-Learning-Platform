package com.olp.service;

import com.olp.dto.QuestionSubtopicAssignmentRequest;
import com.olp.dto.SubtopicRequest;
import com.olp.entity.*;
import com.olp.exception.ResourceNotFoundException;
import com.olp.repository.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class SubtopicServiceCoverageTest {

    private final SubtopicRepository subtopicRepo = mock(SubtopicRepository.class);
    private final QuestionSubtopicRepository qsRepo = mock(QuestionSubtopicRepository.class);
    private final QuestionRepository qRepo = mock(QuestionRepository.class);
    private final CourseRepository courseRepo = mock(CourseRepository.class);
    private final StudentSubtopicMasteryRepository masteryRepo = mock(StudentSubtopicMasteryRepository.class);

    private SubtopicService service() {
        return new SubtopicService(subtopicRepo, qsRepo, qRepo, courseRepo, masteryRepo);
    }

    @Test
    void getCourseSubtopicsAndCreateSubtopicAllBranches() {
        SubtopicService svc = service();
        when(subtopicRepo.findByCourseId(1)).thenReturn(List.of());
        assertTrue(svc.getCourseSubtopics(1).isEmpty());

        when(courseRepo.findById(99)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> svc.createSubtopic(99, new SubtopicRequest()));

        Course c = new Course();
        when(courseRepo.findById(1)).thenReturn(Optional.of(c));
        when(subtopicRepo.save(any())).thenAnswer(i -> i.getArgument(0));

        // parentId == null, slug == null
        SubtopicRequest r1 = new SubtopicRequest();
        r1.setName("Binary Trees!");
        Subtopic s1 = svc.createSubtopic(1, r1);
        assertEquals("binary-trees-", s1.getSlug());

        // parentId != null, slug blank
        Subtopic parent = new Subtopic();
        when(subtopicRepo.findById(5)).thenReturn(Optional.of(parent));
        SubtopicRequest r2 = new SubtopicRequest();
        r2.setName("AVL");
        r2.setParentId(5);
        r2.setSlug("  ");
        Subtopic s2 = svc.createSubtopic(1, r2);
        assertEquals("avl", s2.getSlug());

        // explicit slug
        SubtopicRequest r3 = new SubtopicRequest();
        r3.setName("Heaps");
        r3.setSlug(" CUSTOM-HEAP ");
        Subtopic s3 = svc.createSubtopic(1, r3);
        assertEquals("custom-heap", s3.getSlug());
    }

    @Test
    void assignQuestionSubtopicsAllBranches() {
        SubtopicService svc = service();
        when(qRepo.findById(99)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> svc.assignQuestionSubtopics(99, new QuestionSubtopicAssignmentRequest()));

        Question q = new Question();
        when(qRepo.findById(1)).thenReturn(Optional.of(q));
        when(qsRepo.findByQuestionIdWithSubtopic(1)).thenReturn(List.of());

        QuestionSubtopicAssignmentRequest.TagWeightItem missingItem = new QuestionSubtopicAssignmentRequest.TagWeightItem();
        missingItem.setSubtopicId(77);
        QuestionSubtopicAssignmentRequest reqMissing = new QuestionSubtopicAssignmentRequest();
        reqMissing.setTags(List.of(missingItem));
        when(subtopicRepo.findById(77)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> svc.assignQuestionSubtopics(1, reqMissing));

        Subtopic sub = new Subtopic();
        when(subtopicRepo.findById(2)).thenReturn(Optional.of(sub));
        when(qsRepo.save(any())).thenAnswer(i -> i.getArgument(0));

        QuestionSubtopicAssignmentRequest.TagWeightItem validItem = new QuestionSubtopicAssignmentRequest.TagWeightItem();
        validItem.setSubtopicId(2);
        validItem.setWeight(BigDecimal.ONE);
        validItem.setSource("MANUAL");
        QuestionSubtopicAssignmentRequest reqValid = new QuestionSubtopicAssignmentRequest();
        reqValid.setTags(List.of(validItem));

        assertEquals(1, svc.assignQuestionSubtopics(1, reqValid).size());
        verify(qsRepo, times(2)).deleteAll(anyList());
    }

    @Test
    void backfillSuggestAutoTagsAndHeatmap() {
        SubtopicService svc = service();
        when(courseRepo.findById(99)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> svc.backfillFromLegacyTags(99));

        Course c = new Course();
        when(courseRepo.findById(1)).thenReturn(Optional.of(c));

        Question qAlreadyLinked = new Question();
        qAlreadyLinked.setId(10);
        when(qsRepo.findByQuestionIdWithSubtopic(10)).thenReturn(List.of(new QuestionSubtopic()));

        Question qNullTopicAndTags = new Question();
        qNullTopicAndTags.setId(11);
        when(qsRepo.findByQuestionIdWithSubtopic(11)).thenReturn(List.of());

        Question qBlankTopicAndTags = new Question();
        qBlankTopicAndTags.setId(12);
        qBlankTopicAndTags.setTopic("  ");
        qBlankTopicAndTags.setTags("  ");
        when(qsRepo.findByQuestionIdWithSubtopic(12)).thenReturn(List.of());

        Question qPopulated = new Question();
        qPopulated.setId(13);
        qPopulated.setTopic("Arrays");
        qPopulated.setTags("Sorting, , Graphs");
        when(qsRepo.findByQuestionIdWithSubtopic(13)).thenReturn(List.of());

        when(qRepo.findByCourseIdOrderByCreatedAtDesc(1))
                .thenReturn(List.of(qAlreadyLinked, qNullTopicAndTags, qBlankTopicAndTags, qPopulated));
        when(subtopicRepo.findByCourseIdAndSlug(1, "arrays")).thenReturn(Optional.of(new Subtopic()));
        when(subtopicRepo.findByCourseIdAndSlug(1, "sorting")).thenReturn(Optional.empty());
        when(subtopicRepo.findByCourseIdAndSlug(1, "graphs")).thenReturn(Optional.empty());
        when(subtopicRepo.save(any())).thenAnswer(i -> i.getArgument(0));

        assertEquals(3, svc.backfillFromLegacyTags(1));

        // suggestAutoTagsForQuestion
        when(qRepo.findById(99)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> svc.suggestAutoTagsForQuestion(1, 99));

        Subtopic sub = new Subtopic(c, null, "Arrays", "arrays");
        sub.setId(5);
        when(qRepo.findById(13)).thenReturn(Optional.of(qPopulated));
        when(subtopicRepo.findByCourseId(1)).thenReturn(List.of(sub));
        assertTrue(svc.suggestAutoTagsForQuestion(1, 13).isEmpty());

        LlmOrchestrationService llm = mock(LlmOrchestrationService.class);
        svc.setLlmOrchestrationService(llm);
        when(llm.suggestSubtopicTags(any(), anyList())).thenReturn(List.of(Map.of("name", "Arrays")));
        assertEquals(1, svc.suggestAutoTagsForQuestion(1, 13).size());

        // heatmap
        assertEquals(1, svc.getCourseMasteryHeatmap(1).size());
    }
}
