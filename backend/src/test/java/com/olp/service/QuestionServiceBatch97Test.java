package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.io.IOException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class QuestionServiceBatch97Test {

    final QuestionRepository questions=mock(QuestionRepository.class);final QuestionService service=new QuestionService(questions,mock(CourseRepository.class),mock(CourseInstructorRepository.class),mock(UserRepository.class),new AutoGradingService());
    User instructor(){User u=new User();u.setId(2);u.setRole("instructor");return u;}
    @Test void rejectsNullCreateRequest(){assertThrows(IllegalArgumentException.class,()->service.createQuestion(instructor(),null));verifyNoInteractions(questions);}
    @Test void rejectsNullUpdateRequest(){assertThrows(IllegalArgumentException.class,()->service.updateQuestion(instructor(),3,null));verifyNoInteractions(questions);}
    @Test void rejectsMissingText(){QuestionRequest r=new QuestionRequest();r.setQuestionText("  ");assertThrows(IllegalArgumentException.class,()->ReflectionTestUtils.invokeMethod(service,"validateAndNormalizeQuestion",QuestionType.SHORT_ANSWER,r));}
    @Test void rejectsNegativeMarks(){QuestionRequest r=new QuestionRequest();r.setQuestionText("Explain");r.setDefaultMarks(BigDecimal.valueOf(-1));assertThrows(IllegalArgumentException.class,()->ReflectionTestUtils.invokeMethod(service,"validateAndNormalizeQuestion",QuestionType.SHORT_ANSWER,r));}
    @Test void questionBankFiltersNonmatchingCandidates(){QuestionBankFilterRequest filter=new QuestionBankFilterRequest();filter.setBankOnly(false);filter.setTopic(" networks ");filter.setDifficulty(" hard ");filter.setOrigin(" manual ");filter.setQuestionType("SHORT_ANSWER");Question q=new Question();q.setTopic("Databases");when(questions.findAccessibleByInstructorId(2)).thenReturn(List.of(q));assertTrue(service.searchQuestionBank(instructor(),filter).isEmpty());verify(questions).findAccessibleByInstructorId(2);}
    @Test void searchesQuestionTextAndTopic(){Question q=new Question();q.setQuestionText("Network routing");q.setTopic("Protocols");assertTrue(Boolean.TRUE.equals(ReflectionTestUtils.invokeMethod(service,"matchesSearch",q,"routing")));assertTrue(Boolean.TRUE.equals(ReflectionTestUtils.invokeMethod(service,"matchesSearch",q,"protocols")));}

}
