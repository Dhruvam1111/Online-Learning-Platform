package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.service.*;
import com.olp.exception.*;
import com.olp.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.context.ApplicationEventPublisher;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class InstructorLectureServiceBatch104Test {

    final CourseRepository courses=mock(CourseRepository.class);
    final LectureRepository lectures=mock(LectureRepository.class);
    final InstructorLectureService service=new InstructorLectureService(courses,lectures,mock(UserRepository.class));
    User owner(){User u=new User();u.setId(1);u.setRole("instructor");u.setAccountStatus("active");return u;}
    @Test void blankEffectiveUrlRejectedBeforeSaving(){User u=owner();Course c=new Course();c.setId(4);c.setInstructor(u);Lecture l=new Lecture();l.setCourse(c);when(courses.findById(4)).thenReturn(Optional.of(c));when(lectures.findById(9)).thenReturn(Optional.of(l));UpdateLectureRequest r=mock(UpdateLectureRequest.class);when(r.getEffectiveYoutubeUrl()).thenReturn(" ");assertThrows(IllegalArgumentException.class,()->service.updateLecture(u,4,9,r));verify(lectures,never()).save(any());}
    @Test void legacyConstructorDoesNotAuthorizeNonOwner(){User u=owner();Course c=new Course();c.setId(4);when(courses.findById(4)).thenReturn(Optional.of(c));assertThrows(AccessDeniedException.class,()->service.getCourseLectures(u,4));verifyNoInteractions(lectures);}

}
