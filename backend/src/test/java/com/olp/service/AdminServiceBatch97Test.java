package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.io.IOException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class AdminServiceBatch97Test {

    final UserRepository users=mock(UserRepository.class);final CourseRepository courses=mock(CourseRepository.class);final CourseInstructorRepository mappings=mock(CourseInstructorRepository.class);final EmailService email=mock(EmailService.class);
    final AdminService service=new AdminService(users,courses,null,email);final Course course=new Course();final User instructor=new User();
    void setup(){course.setId(3);course.setTitle("Networks");instructor.setId(7);instructor.setRole("instructor");instructor.setEmail("teacher@example.test");instructor.setName("Teacher");when(courses.findById(3)).thenReturn(Optional.of(course));when(users.findById(7)).thenReturn(Optional.of(instructor));ReflectionTestUtils.setField(service,"courseInstructorRepository",mappings);}
    @Test void removingPrimaryOwnerIsRejected(){setup();course.setInstructor(instructor);assertThrows(IllegalArgumentException.class,()->service.removeCourseInstructor(3,7));verifyNoInteractions(mappings,email);}
    @Test void missingMappingCannotBeRemoved(){setup();assertThrows(ResourceNotFoundException.class,()->service.removeCourseInstructor(3,7));verify(mappings,never()).delete(any());verifyNoInteractions(email);}
    @Test void removingCoInstructorDeletesMappingAndNotifies(){setup();CourseInstructor mapping=new CourseInstructor();when(mappings.findByCourseIdAndInstructorId(3,7)).thenReturn(Optional.of(mapping));service.removeCourseInstructor(3,7);verify(mappings).delete(mapping);verify(email).sendCourseInstructorChangeEmail(eq("teacher@example.test"),eq("Teacher"),eq("Networks"),eq("REMOVED"),anyString());}
    @Test void rejectsInactiveAssignedInstructor(){setup();instructor.setAccountStatus("suspended");AssignCourseInstructorRequest r=new AssignCourseInstructorRequest();r.setInstructorId(7);assertThrows(IllegalArgumentException.class,()->service.assignCourseInstructor(3,r));verify(courses,never()).save(any());}

}
