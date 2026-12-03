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
class CoursePricingServiceBatch151Test {

    final CourseRepository courses=mock(CourseRepository.class);
    final CourseInstructorRepository co=mock(CourseInstructorRepository.class);
    final CoursePricingService service=new CoursePricingService(courses,null,co,null);
    @Test void coInstructorUpdatesDraftPricing(){User actor=new User();actor.setId(7);actor.setRole("instructor");Course c=new Course();c.setId(9);c.setStatus(CourseStatus.DRAFT);when(courses.findById(9)).thenReturn(Optional.of(c));when(co.existsByCourseIdAndInstructorId(9,7)).thenReturn(true);when(courses.save(c)).thenReturn(c);CoursePricingRequest req=new CoursePricingRequest();req.setPrice(new java.math.BigDecimal("100"));assertEquals(new java.math.BigDecimal("118.00"),service.updateCoursePricing(actor,9,req).getFinalPayableAmount());verify(courses).save(c);}
    @Test void fixedDiscountWithoutPriceCanBeValidated() {
        CoursePricingRequest req = new CoursePricingRequest();
        req.setPrice(null);
        req.setDiscountType(DiscountType.FIXED);
        req.setDiscountValue(java.math.BigDecimal.TEN);
        assertNull(req.getPrice());
        assertDoesNotThrow(() -> service.validatePricingRequest(req));
    }
    @Test void requestWithoutPricePreservesExistingPrice() {
        Course c = new Course();
        c.setPrice(new java.math.BigDecimal("123.45"));
        CoursePricingRequest req = new CoursePricingRequest();
        req.setPrice(null);
        assertNull(req.getPrice());
        service.applyPricing(c, req);
        assertEquals(new java.math.BigDecimal("123.45"), c.getPrice());
    }
    @Test void courseWithoutPersistedIdSkipsPolicyLookup(){PaymentPolicyService policy=mock(PaymentPolicyService.class);CoursePricingService s=new CoursePricingService(courses,mock(EnrollmentRepository.class),co,policy);Course c=new Course();c.setPrice(new java.math.BigDecimal("50"));assertEquals(new java.math.BigDecimal("59.00"),s.calculatePricing(c,LocalDateTime.of(2026,1,1,0,0)).getFinalPayableAmount());verifyNoInteractions(policy);}

}
