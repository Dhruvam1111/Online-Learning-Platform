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
class LlmOrchestrationServiceBatch176Test {

    final LlmOrchestrationService service=new LlmOrchestrationService(mock(LectureContextPyramidService.class),mock(AiLectureSynthesisRepository.class),mock(LessonRepository.class),new com.fasterxml.jackson.databind.ObjectMapper());
    @Test void fallbackWithMalformedTrajectoryReturnsEmptyJson(){String result=org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"generateFallbackJson",Map.of("trajectory","invalid"));assertEquals("{}",result);}
    @Test void fallbackWithoutContextUsesDefaultTitles() throws Exception {String result=org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"generateFallbackJson",Map.of());var json=new com.fasterxml.jackson.databind.ObjectMapper().readTree(result);assertTrue(json.get("executiveSummary").asText().contains("Lesson within Course"));assertEquals("SOCRATES_OS_PYTHON",json.get("modelProvider").asText());assertTrue(json.get("quizQuestions").isArray());}

}
