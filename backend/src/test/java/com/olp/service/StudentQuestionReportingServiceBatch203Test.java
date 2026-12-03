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
class StudentQuestionReportingServiceBatch203Test {

    @Test void resolvedStudentIsReturnedWithoutModification(){var alerts=mock(ReportedQuestionAlertService.class);var s=new StudentQuestionReportingService(alerts,null,null,null,null,null);User u=new User();u.setId(202);u.setRole("student");Authentication auth=mock(Authentication.class);when(alerts.resolveUser(auth)).thenReturn(u);assertSame(u,s.currentStudent(auth));}

}
