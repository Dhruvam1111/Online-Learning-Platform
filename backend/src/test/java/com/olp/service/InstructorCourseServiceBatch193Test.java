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
class InstructorCourseServiceBatch193Test {

    final CourseRepository courses=mock(CourseRepository.class);final CoursePrerequisiteRepository prerequisites=mock(CoursePrerequisiteRepository.class);final CoursePricingService pricing=mock(CoursePricingService.class);
    final InstructorCourseService service=new InstructorCourseService(courses,mock(UserRepository.class),null,prerequisites,null,null,pricing);
    User owner(){User u=new User();u.setId(191);u.setRole("instructor");u.setAccountStatus("active");return u;}
    void persist(){when(courses.save(any(Course.class))).thenAnswer(i->{Course c=i.getArgument(0);c.setId(192);return c;});when(prerequisites.save(any(CoursePrerequisite.class))).thenAnswer(i->i.getArgument(0));}
    @Test void nullDraftRequestUsesDefaultTitleAndCategory(){persist();var response=service.saveDraft(owner(),(CourseDraftRequest)null);assertEquals("Untitled Draft",response.getTitle());assertEquals("General",response.getCategory());verifyNoInteractions(pricing,prerequisites);}
    @Test void newDraftDelegatesPricingAndPersistsSkillPrerequisite(){persist();CourseDraftRequest req=new CourseDraftRequest();req.setTitle(" Networks ");req.setPrice(java.math.BigDecimal.TEN);req.setPrerequisites(List.of(new CoursePrerequisiteRequest("SKILL","Java")));var response=service.saveDraft(owner(),req);assertEquals("Networks",response.getTitle());verify(pricing).validatePricingRequest(any(CoursePricingRequest.class));verify(pricing).applyPricing(any(Course.class),any(CoursePricingRequest.class));verify(prerequisites).save(any(CoursePrerequisite.class));}
    @Test void draftUpdateReplacesPrerequisites(){User u=owner();Course c=new Course(u,"Networks",null,"General",CourseStatus.DRAFT);c.setId(192);when(courses.findById(192)).thenReturn(Optional.of(c));persist();CourseDraftRequest req=new CourseDraftRequest();req.setPrerequisites(List.of(new CoursePrerequisiteRequest("SKILL","Java")));service.saveDraft(u,192,req);assertEquals(1,c.getPrerequisites().size());verify(prerequisites).save(any(CoursePrerequisite.class));}

}
