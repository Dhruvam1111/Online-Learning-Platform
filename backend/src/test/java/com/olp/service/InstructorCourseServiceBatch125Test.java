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
class InstructorCourseServiceBatch125Test {

    final CourseRepository courses=mock(CourseRepository.class);
    final InstructorCourseService service=new InstructorCourseService(courses,mock(UserRepository.class));
    User instructor(){User u=new User();u.setId(7);u.setRole("instructor");u.setAccountStatus("active");return u;}
    @Test void nullCreationRequestRejected(){assertEquals("Course request cannot be null",assertThrows(IllegalArgumentException.class,()->service.createCourse(instructor(),null)).getMessage());verifyNoInteractions(courses);}
    @Test void overlongTitleRejected(){CreateCourseRequest r=new CreateCourseRequest();r.setTitle("a".repeat(201));assertEquals("Title must be 200 characters or fewer",assertThrows(IllegalArgumentException.class,()->service.createCourse(instructor(),r)).getMessage());verifyNoInteractions(courses);}
    @Test void overlongCategoryRejected(){CreateCourseRequest r=new CreateCourseRequest();r.setTitle("Networks");r.setCategory("a".repeat(101));assertEquals("Category must be 100 characters or fewer",assertThrows(IllegalArgumentException.class,()->service.createCourse(instructor(),r)).getMessage());verifyNoInteractions(courses);}
    @Test void conflictingDraftIdRejected(){CourseDraftRequest r=new CourseDraftRequest();r.setId(3);assertEquals("Course ID in path and body do not match",assertThrows(IllegalArgumentException.class,()->service.saveDraft(instructor(),2,r)).getMessage());verifyNoInteractions(courses);}
    @Test void draftCategoryLimitEnforced(){CourseDraftRequest r=new CourseDraftRequest();r.setCategory("a".repeat(101));assertEquals("Category must be 100 characters or fewer",assertThrows(IllegalArgumentException.class,()->service.saveDraft(instructor(),null,r)).getMessage());verifyNoInteractions(courses);}
    @Test void confirmedDeletionCannotDeleteMissingCourse(){when(courses.findById(9)).thenReturn(Optional.empty());assertEquals("Course not found with id: 9",assertThrows(ResourceNotFoundException.class,()->service.deleteCourse(instructor(),9,Boolean.TRUE)).getMessage());verify(courses,never()).save(any());}

}
