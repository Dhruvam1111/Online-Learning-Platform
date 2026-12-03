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
class CourseCatalogServiceBatch209Test {

    @Test void catalogDisplaysCalculatedPayableAmount(){CoursePricingService pricing=mock(CoursePricingService.class);var service=new CourseCatalogService(mock(CourseRepository.class),mock(LectureRepository.class),mock(ReviewRepository.class),mock(BookmarkRepository.class),mock(EnrollmentRepository.class),mock(UserRepository.class),null,null,pricing);Course c=new Course();c.setId(209);c.setTitle("Networks");c.setStatus(CourseStatus.PUBLISHED);CoursePricingResponse p=new CoursePricingResponse();p.setFinalPayableAmount(new java.math.BigDecimal("118.00"));when(pricing.calculatePricing(c)).thenReturn(p);assertEquals(new java.math.BigDecimal("118.00"),service.mapToPublicCourseResponses(List.of(c),null).get(0).getFinalPayableAmount());}

}
