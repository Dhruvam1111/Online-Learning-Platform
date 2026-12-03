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
class ScheduledContentReleaseServiceBatch203Test {

    @Test void missingInstructorCannotAccessAssociatedCourse(){var s=new ScheduledContentReleaseService(null,null,null,null,null);assertEquals("Full authentication is required",assertThrows(org.springframework.security.access.AccessDeniedException.class,()->org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"assertInstructorAccess",new Course(),null)).getMessage());}

}
