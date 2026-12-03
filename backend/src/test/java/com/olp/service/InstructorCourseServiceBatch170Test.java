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
class InstructorCourseServiceBatch170Test {

    final CourseRepository courses=mock(CourseRepository.class);
    final InstructorCourseService service=new InstructorCourseService(courses,mock(UserRepository.class));
    User owner(){User u=new User();u.setId(31);u.setRole("instructor");u.setAccountStatus("active");return u;}
    @Test void searchWithoutStatusUsesSearchQuery(){User u=owner();when(courses.searchAssociatedCoursesByInstructor(eq(31),eq("networks"),any(org.springframework.data.domain.Pageable.class))).thenReturn(org.springframework.data.domain.Page.empty());var result=service.getMyCourses(u,null," networks ",0,10);assertEquals(0L,result.getTotalElements());verify(courses).searchAssociatedCoursesByInstructor(eq(31),eq("networks"),any(org.springframework.data.domain.Pageable.class));}
    @Test void newDraftStoresPricingAndTrimmedCategoryWithoutPricingService(){User u=owner();CourseDraftRequest req=new CourseDraftRequest(" Networks ","Description"," Computing ");req.setPrice(new java.math.BigDecimal("350"));req.setDiscountType(DiscountType.FIXED);req.setDiscountValue(new java.math.BigDecimal("25"));req.setEnrollmentLimit(20);when(courses.save(any(Course.class))).thenAnswer(i->{Course c=i.getArgument(0);c.setId(32);return c;});var result=service.saveDraft(u,req);assertEquals("Computing",result.getCategory());assertEquals(0,new java.math.BigDecimal("350").compareTo(result.getPrice()));ArgumentCaptor<Course> cap=ArgumentCaptor.forClass(Course.class);verify(courses).save(cap.capture());assertEquals(DiscountType.FIXED,cap.getValue().getDiscountType());assertEquals(20,cap.getValue().getEnrollmentLimit());}
    @Test void existingDraftUpdatesPricingDatesCategoryAndOutcomes(){User u=owner();Course c=new Course();c.setId(32);c.setInstructor(u);c.setTitle(" ");c.setStatus(CourseStatus.DRAFT);when(courses.findById(32)).thenReturn(Optional.of(c));when(courses.save(c)).thenReturn(c);CourseDraftRequest req=new CourseDraftRequest();req.setTitle("  ");req.setCategory(" Computing ");req.setLearningOutcomes(List.of(" Routing "));req.setPrice(new java.math.BigDecimal("300"));req.setDiscountType(DiscountType.PERCENTAGE);req.setDiscountValue(java.math.BigDecimal.TEN);req.setDiscountStartDate(LocalDateTime.of(2030,1,1,0,0));req.setDiscountEndDate(LocalDateTime.of(2030,2,1,0,0));req.setEnrollmentLimit(50);service.saveDraft(u,32,req);assertEquals("Untitled Draft",c.getTitle());assertEquals("Computing",c.getCategory());assertEquals(List.of("Routing"),c.getLearningOutcomesList());assertEquals(req.getPrice(),c.getPrice());assertEquals(req.getDiscountType(),c.getDiscountType());assertEquals(req.getDiscountValue(),c.getDiscountValue());assertEquals(req.getDiscountStartDate(),c.getDiscountStartDate());assertEquals(req.getDiscountEndDate(),c.getDiscountEndDate());assertEquals(50,c.getEnrollmentLimit());verify(courses).save(c);}

}
