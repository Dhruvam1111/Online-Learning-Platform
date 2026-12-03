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
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class CourseStructureServiceBatch115Test {

    final CourseRepository courses=mock(CourseRepository.class);
    final CourseInstructorRepository instructors=mock(CourseInstructorRepository.class);
    final UserRepository users=mock(UserRepository.class);
    final CourseStructureService service=new CourseStructureService(courses,mock(CourseModuleRepository.class),mock(CourseSectionRepository.class),mock(LessonRepository.class),instructors,users);
    @Test void compatibilityConstructorPreservesCoInstructorAccess(){User user=new User();user.setId(4);user.setRole("instructor");user.setAccountStatus("active");Course course=new Course();course.setId(5);when(courses.findById(5)).thenReturn(Optional.of(course));when(instructors.existsByCourseIdAndInstructorId(5,4)).thenReturn(true);assertSame(course,service.verifyCourseAssociation(5,user));}
    @Test void resolveUserReturnsAuthenticatedEntity(){Authentication auth=mock(Authentication.class);User user=new User();when(auth.getPrincipal()).thenReturn(user);assertSame(user,service.resolveUser(auth));verifyNoInteractions(users);}
    @Test void resolveUserRejectsMissingAuthentication(){assertThrows(InvalidCredentialsException.class,()->service.resolveUser(null));verifyNoInteractions(users);}

}
