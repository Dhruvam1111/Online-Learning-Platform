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
class InstructorCourseServiceBatch188Test {

    final CourseRepository courses=mock(CourseRepository.class);
    final InstructorCourseService service=new InstructorCourseService(courses,mock(UserRepository.class));
    final User owner=new User(); final Course course=new Course();
    void setup(CourseStatus status){owner.setId(188);owner.setRole("instructor");owner.setAccountStatus("active");course.setId(189);course.setInstructor(owner);course.setTitle("Original");course.setStatus(status);when(courses.findById(189)).thenReturn(Optional.of(course));when(courses.save(course)).thenReturn(course);}
    UpdateCourseRequest request(){return new UpdateCourseRequest("Original",null);}
    void update(UpdateCourseRequest req){service.updateCourse(owner,189,req);}
    @Test void archivedCourseRejectsEdits(){setup(CourseStatus.ARCHIVED);assertEquals("Cannot edit an archived course",assertThrows(IllegalStateException.class,()->update(request())).getMessage());verify(courses,never()).save(any());}
    @Test void publishedCoursePricingChangesTriggerReview(){setup(CourseStatus.PUBLISHED);var req=request();req.setPrice(new java.math.BigDecimal("200"));req.setDiscountType(DiscountType.FIXED);req.setDiscountValue(new java.math.BigDecimal("20"));req.setDiscountStartDate(LocalDateTime.of(2030,1,1,0,0));req.setDiscountEndDate(LocalDateTime.of(2030,2,1,0,0));req.setEnrollmentLimit(40);update(req);assertEquals(CourseStatus.PENDING_REVIEW,course.getStatus());assertEquals(req.getPrice(),course.getPrice());assertEquals(req.getDiscountType(),course.getDiscountType());assertEquals(req.getDiscountValue(),course.getDiscountValue());assertEquals(req.getDiscountStartDate(),course.getDiscountStartDate());assertEquals(req.getDiscountEndDate(),course.getDiscountEndDate());assertEquals(40,course.getEnrollmentLimit());}
    @Test void unchangedPricingKeepsPublishedStatus(){setup(CourseStatus.PUBLISHED);course.setPrice(new java.math.BigDecimal("200.00"));course.setDiscountType(DiscountType.FIXED);course.setDiscountValue(java.math.BigDecimal.TEN);course.setDiscountStartDate(LocalDateTime.of(2030,1,1,0,0));course.setDiscountEndDate(LocalDateTime.of(2030,2,1,0,0));course.setEnrollmentLimit(40);var req=request();req.setPrice(new java.math.BigDecimal("200.0"));req.setDiscountType(course.getDiscountType());req.setDiscountValue(course.getDiscountValue());req.setDiscountStartDate(course.getDiscountStartDate());req.setDiscountEndDate(course.getDiscountEndDate());req.setEnrollmentLimit(40);update(req);assertEquals(CourseStatus.PUBLISHED,course.getStatus());verify(courses).save(course);}
    @Test void previouslyConfiguredDatesAndLimitCanChangeIndependently(){setup(CourseStatus.DRAFT);course.setDiscountStartDate(LocalDateTime.of(2030,1,1,0,0));course.setDiscountEndDate(LocalDateTime.of(2030,2,1,0,0));course.setEnrollmentLimit(40);var req=request();req.setDiscountStartDate(LocalDateTime.of(2030,3,1,0,0));req.setDiscountEndDate(LocalDateTime.of(2030,4,1,0,0));req.setEnrollmentLimit(60);update(req);assertEquals(req.getDiscountStartDate(),course.getDiscountStartDate());assertEquals(req.getDiscountEndDate(),course.getDiscountEndDate());assertEquals(60,course.getEnrollmentLimit());assertEquals(CourseStatus.DRAFT,course.getStatus());}
    @Test void missingCoursePrerequisiteReferenceAndTitleAreRejected(){var req=new CoursePrerequisiteRequest("COURSE",null,"  ",null);assertEquals("Course prerequisite must specify either requiredCourseId or title",assertThrows(IllegalArgumentException.class,()->org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"validatePrerequisites",Arrays.asList(null,req),189)).getMessage());}
    @Test void inferredCourseAndSkillPrerequisitesAreAccepted(){Course required=new Course();required.setId(190);when(courses.findById(190)).thenReturn(Optional.of(required));assertDoesNotThrow(()->org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"validatePrerequisites",Arrays.asList(null,new CoursePrerequisiteRequest("",190,null,null),new CoursePrerequisiteRequest(null,null," Java ",null)),189));verify(courses).findById(190);}

}
