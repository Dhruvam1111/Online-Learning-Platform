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
class StudentAiLearningServiceBatch240Test {

    @Test void legacyAttemptWithoutStudentCannotExposeQuestion(){QuestionRepository questions=mock(QuestionRepository.class);ExamAttemptRepository attempts=mock(ExamAttemptRepository.class);var s=new StudentAiLearningService(null,null,null,null,questions,null,attempts,null);User u=new User();u.setId(240);when(questions.findByIdWithDetails(2)).thenReturn(Optional.of(new Question()));when(attempts.findById(3)).thenReturn(Optional.of(mock(ExamAttempt.class)));assertThrows(org.springframework.security.access.AccessDeniedException.class,()->s.getQuestionExplanation(u,2,3));}

}
