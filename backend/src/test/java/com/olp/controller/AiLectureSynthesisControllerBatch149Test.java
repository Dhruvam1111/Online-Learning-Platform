package com.olp.controller;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.service.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.mock.web.MockMultipartFile;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class AiLectureSynthesisControllerBatch149Test {
    final LessonRepository lessons=mock(LessonRepository.class);
    final AiLectureSynthesisRepository syntheses=mock(AiLectureSynthesisRepository.class);
    final LectureNotesDocumentRepository documents=mock(LectureNotesDocumentRepository.class);
    final LlmOrchestrationService orchestration=mock(LlmOrchestrationService.class);
    final AiLectureSynthesisController controller=new AiLectureSynthesisController(orchestration,mock(LectureDocumentTextExtractor.class),documents,syntheses,lessons,mock(UserRepository.class),mock(QuestionRepository.class),new ObjectMapper());
    Authentication actor(){User u=new User();u.setId(7);u.setRole("instructor");Authentication a=mock(Authentication.class);when(a.getPrincipal()).thenReturn(u);return a;}
    @Test void uploadRejectsUnknownLessonBeforeWritingFile(){when(lessons.findById(88)).thenReturn(Optional.empty());assertEquals("Lesson not found with id: 88",assertThrows(IllegalArgumentException.class,()->controller.uploadNotesDocument(88,new MockMultipartFile("file","notes.txt","text/plain",new byte[]{1}),actor())).getMessage());verifyNoInteractions(documents,orchestration);}
    @Test void uploadRejectsEmptyFileForExistingLesson(){when(lessons.findById(88)).thenReturn(Optional.of(new Lesson()));assertEquals("Uploaded file cannot be empty",assertThrows(IllegalArgumentException.class,()->controller.uploadNotesDocument(88,new MockMultipartFile("file",new byte[0]),actor())).getMessage());verifyNoInteractions(documents,orchestration);}
    @Test void updateRejectsUnknownSynthesis(){when(syntheses.findById(89)).thenReturn(Optional.empty());assertEquals("Synthesis not found with id: 89",assertThrows(IllegalArgumentException.class,()->controller.updateSynthesisDraft(89,null,actor())).getMessage());verify(syntheses,never()).save(any());}
    @Test void publishRejectsUnknownSynthesis(){when(syntheses.findById(89)).thenReturn(Optional.empty());assertEquals("Synthesis not found with id: 89",assertThrows(IllegalArgumentException.class,()->controller.publishSynthesis(89,null,actor())).getMessage());verify(syntheses,never()).save(any());}
}
