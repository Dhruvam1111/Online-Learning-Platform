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
class InstructorCourseServiceBatch143Test {

    final CourseRepository courses=mock(CourseRepository.class);final InstructorCourseService service=new InstructorCourseService(courses,mock(UserRepository.class));
    User owner(){User u=new User();u.setId(1);u.setRole("instructor");u.setAccountStatus("active");return u;}
    Course draft(User owner){Course c=new Course();c.setId(5);c.setInstructor(owner);c.setStatus(CourseStatus.DRAFT);c.setTitle("Original");when(courses.findById(5)).thenReturn(Optional.of(c));return c;}
    @Test void unauthenticatedUserCannotListCourseInstructors(){assertEquals("User is not authenticated",assertThrows(InvalidCredentialsException.class,()->service.getCourseInstructors(null,5)).getMessage());verifyNoInteractions(courses);}
    @Test void missingAssociationRepositoryRejectsRemoval(){User owner=owner();draft(owner);assertEquals("CourseInstructorRepository is not configured",assertThrows(IllegalStateException.class,()->service.removeCourseInstructor(owner,5,2)).getMessage());verify(courses,never()).save(any());}
    @Test void oversizedTitleInExistingDraftRejected(){User owner=owner();Course c=draft(owner);var request=new CourseDraftRequest();request.setTitle("x".repeat(201));assertEquals("Title must be 200 characters or fewer",assertThrows(IllegalArgumentException.class,()->service.saveDraft(owner,5,request)).getMessage());assertEquals("Original",c.getTitle());verify(courses,never()).save(any());}
    @Test void oversizedCategoryInExistingDraftRejected(){User owner=owner();draft(owner);var request=new CourseDraftRequest();request.setCategory("x".repeat(101));assertEquals("Category must be 100 characters or fewer",assertThrows(IllegalArgumentException.class,()->service.saveDraft(owner,5,request)).getMessage());verify(courses,never()).save(any());}

}
