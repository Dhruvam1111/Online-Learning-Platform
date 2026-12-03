package com.olp.service;

import com.olp.dto.QuestionBankFilterRequest;
import com.olp.dto.QuestionResponse;
import com.olp.entity.Question;
import com.olp.entity.QuestionType;
import com.olp.entity.User;
import com.olp.repository.CourseRepository;
import com.olp.repository.CourseInstructorRepository;
import com.olp.repository.QuestionRepository;
import com.olp.repository.UserRepository;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class QuestionServiceBatch227Test {
    private final QuestionRepository questions = mock(QuestionRepository.class);
    private final QuestionService service = new QuestionService(questions,
            mock(CourseRepository.class), mock(CourseInstructorRepository.class),
            mock(UserRepository.class), null);

    private User actor() {
        User user = new User();
        user.setId(227);
        user.setRole("admin");
        user.setAccountStatus("active");
        return user;
    }

    private QuestionBankFilterRequest allVersionsAndSources() {
        QuestionBankFilterRequest filter = new QuestionBankFilterRequest();
        filter.setBankOnly(false);
        filter.setIsLatest(false);
        return filter;
    }

    @Test void combinedFiltersUseAccessibleQuestionRepository() {
        Question valid = new Question();
        valid.setId(1);
        valid.setQuestionText("Routing question");
        valid.setTopic("Networks");
        valid.setDifficulty("EASY");
        valid.setQuestionType(QuestionType.MULTIPLE_CHOICE);
        valid.setOrigin("MANUAL");
        Question noTopic = mock(Question.class);
        Question noDifficulty = mock(Question.class);
        when(noDifficulty.getTopic()).thenReturn("Networks");
        Question wrongDifficulty = mock(Question.class);
        when(wrongDifficulty.getTopic()).thenReturn("Networks");
        when(wrongDifficulty.getDifficulty()).thenReturn("HARD");
        Question wrongType = mock(Question.class);
        when(wrongType.getTopic()).thenReturn("Networks");
        when(wrongType.getDifficulty()).thenReturn("EASY");
        when(wrongType.getQuestionType()).thenReturn(QuestionType.NUMERICAL);
        Question noOrigin = mock(Question.class);
        when(noOrigin.getTopic()).thenReturn("Networks");
        when(noOrigin.getDifficulty()).thenReturn("EASY");
        when(noOrigin.getQuestionType()).thenReturn(QuestionType.MULTIPLE_CHOICE);
        when(questions.findAccessibleByInstructorId(227)).thenReturn(
                List.of(valid, noTopic, noDifficulty, wrongDifficulty, wrongType, noOrigin));
        QuestionBankFilterRequest filter = allVersionsAndSources();
        filter.setTopic("network");
        filter.setDifficulty("easy");
        filter.setQuestionType("MULTIPLE_CHOICE");
        filter.setOrigin("manual");
        assertEquals(List.of(1), service.searchQuestionBank(actor(), filter)
                .stream().map(QuestionResponse::getId).toList());
        verify(questions).findAccessibleByInstructorId(227);
        verify(questions, never()).findBankQuestionsAccessibleByInstructorId(anyInt());
    }

    @Test void keywordMatchesExplanationAndTagsAcrossAccessibleQuestions() {
        Question a = new Question();
        a.setId(2);
        a.setQuestionText("A");
        a.setExplanation("Routing");
        Question b = new Question();
        b.setId(3);
        b.setQuestionText("B");
        b.setTags("Routing,IP");
        Question c = new Question();
        c.setId(4);
        c.setQuestionText("Unrelated");
        c.setTopic("Algebra");
        c.setTags("Math");
        c.setExplanation("Equations");
        when(questions.findAccessibleByInstructorId(227)).thenReturn(List.of(a,b,c));
        QuestionBankFilterRequest filter = allVersionsAndSources();
        filter.setSearch("routing");
        assertEquals(List.of(2,3), service.searchQuestionBank(actor(), filter)
                .stream().map(QuestionResponse::getId).toList());
        verify(questions).findAccessibleByInstructorId(227);
    }

    @Test void defaultBankFilterExcludesNonBankAndOldVersions() {
        Question current = new Question();
        current.setId(5);
        current.setIsBankQuestion(true);
        current.setIsLatest(true);
        Question old = new Question();
        old.setId(6);
        old.setIsBankQuestion(true);
        old.setIsLatest(false);
        Question nonBank = new Question();
        nonBank.setId(7);
        nonBank.setIsBankQuestion(false);
        nonBank.setIsLatest(true);
        when(questions.findBankQuestionsAccessibleByInstructorId(227))
                .thenReturn(List.of(current,old,nonBank));
        assertEquals(List.of(5), service.searchQuestionBank(actor(), null)
                .stream().map(QuestionResponse::getId).toList());
        verify(questions).findBankQuestionsAccessibleByInstructorId(227);
    }
}
