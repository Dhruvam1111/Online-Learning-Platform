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
class CoursePricingServiceBatch223Test {

    final EnrollmentRepository enrollments=mock(EnrollmentRepository.class); final CoursePricingService service=new CoursePricingService(mock(CourseRepository.class),enrollments,null,null);
    @Test void enrollmentLimitHandlesAbsentAndBoundaryValues(){Course c=new Course();c.setId(223);assertFalse(service.isEnrollmentLimitReached((Course)null));for(Integer limit:Arrays.asList(null,0,-1)){org.springframework.test.util.ReflectionTestUtils.setField(c,"enrollmentLimit",limit);assertFalse(service.isEnrollmentLimitReached(c));}verifyNoInteractions(enrollments);c.setEnrollmentLimit(2);when(enrollments.countByCourseId(223)).thenReturn(1L,2L,3L);assertFalse(service.isEnrollmentLimitReached(c));assertTrue(service.isEnrollmentLimitReached(c));assertTrue(service.isEnrollmentLimitReached(c));}
    @Test void oneSidedDiscountDatesAreValid(){CoursePricingRequest r=new CoursePricingRequest();r.setPrice(new java.math.BigDecimal("100"));r.setDiscountType(DiscountType.FIXED);r.setDiscountValue(new java.math.BigDecimal("50"));r.setDiscountStartDate(LocalDateTime.of(2026,1,1,0,0));assertDoesNotThrow(()->service.validatePricingRequest(r));r.setDiscountStartDate(null);r.setDiscountEndDate(LocalDateTime.of(2026,12,1,0,0));assertDoesNotThrow(()->service.validatePricingRequest(r));}

}
