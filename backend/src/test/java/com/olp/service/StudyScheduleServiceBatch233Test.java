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
class StudyScheduleServiceBatch233Test {

    @Test void explicitGenerationWindowWithNoEnrollmentsCreatesNothing(){StudyScheduleRepository schedules=mock(StudyScheduleRepository.class);EnrollmentRepository enrollments=mock(EnrollmentRepository.class);var s=new StudyScheduleService(schedules,enrollments,null,null,null,null,null);User u=new User();u.setId(233);when(enrollments.findByStudentId(233)).thenReturn(List.of());StudyScheduleGenerateRequest r=new StudyScheduleGenerateRequest();r.setDaysAhead(3);r.setTimeZone("UTC");assertTrue(s.generatePersonalizedSchedule(u,r).isEmpty());r.setDaysAhead(0);assertTrue(s.generatePersonalizedSchedule(u,r).isEmpty());verifyNoInteractions(schedules);}

}
