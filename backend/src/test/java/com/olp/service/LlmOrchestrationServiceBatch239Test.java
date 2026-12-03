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
class LlmOrchestrationServiceBatch239Test {

    @Test void fallbackReplyLimitsQuotedMaterialAndOmitsAttachmentHeading(){var s=new LlmOrchestrationService(null,null,null,new com.fasterxml.jackson.databind.ObjectMapper());String response=org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"buildDynamicAssistantReply","Routing","Networks","Lecture","\nAttached Materials: notes.pdf\nFirst fact\nSecond fact\nThird fact\nFourth fact");assertTrue(response.contains("> First fact"));assertTrue(response.contains("> Third fact"));assertFalse(response.contains("> Fourth fact"));assertFalse(response.contains("> Attached Materials:"));}

}
