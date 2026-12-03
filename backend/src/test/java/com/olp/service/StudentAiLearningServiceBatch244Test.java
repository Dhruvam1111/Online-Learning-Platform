package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import com.olp.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.mock.web.MockMultipartFile;
import org.mockito.ArgumentCaptor;
import java.util.*;
import java.time.*;
import java.sql.ResultSet;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class StudentAiLearningServiceBatch244Test {

    @Test void legacyQuestionUsesFallbackExplanationMetadata(){QuestionRepository repo=mock(QuestionRepository.class);var s=new StudentAiLearningService(null,null,null,null,repo,null,null,null);Question q=mock(Question.class);when(q.getId()).thenReturn(244);when(q.getQuestionText()).thenReturn("Explain routing");when(repo.findByIdWithDetails(244)).thenReturn(Optional.of(q));User u=new User();u.setId(245);var result=s.getQuestionExplanation(u,244,null);assertEquals("See rubric",result.getCorrectAnswer());assertEquals("General",result.getTopic());assertEquals("MULTIPLE_CHOICE",result.getQuestionType());assertEquals("Review module: General",result.getRecommendedStudyTopic());}

}
