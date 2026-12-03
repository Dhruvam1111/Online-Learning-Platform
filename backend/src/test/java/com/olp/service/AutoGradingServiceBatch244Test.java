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
class AutoGradingServiceBatch244Test {

    @Test void absentQuestionListProducesZeroMarksAndDoesNotPassPositiveThreshold(){Quiz quiz=new Quiz();quiz.setId(244);quiz.setPassingMarks(java.math.BigDecimal.ONE);var result=new AutoGradingService().evaluateQuizSubmission(quiz,null,List.of(),new GradingPolicy(false,false,null));assertEquals(new java.math.BigDecimal("0.00"),result.getTotalAwardedMarks());assertEquals(new java.math.BigDecimal("0.00"),result.getTotalMaxMarks());assertFalse(result.getPassed());assertTrue(result.getResults().isEmpty());}

}
