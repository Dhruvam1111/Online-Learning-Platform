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
class CourseAssociationServiceBatch158Test {

    final CourseAssociationRequestRepository requests=mock(CourseAssociationRequestRepository.class);final CourseInstructorRepository instructors=mock(CourseInstructorRepository.class);final CourseRepository courses=mock(CourseRepository.class);final CourseAssociationService service=new CourseAssociationService(requests,instructors,courses,mock(UserRepository.class),null);
    User actor(){User u=new User();u.setId(7);u.setRole("instructor");u.setAccountStatus("active");return u;}
    @Test void whitespaceMessageIsPersistedAsNull(){Course c=new Course();c.setId(9);c.setTitle("Networks");c.setStatus(CourseStatus.PUBLISHED);when(courses.findById(9)).thenReturn(Optional.of(c));when(requests.save(any(CourseAssociationRequest.class))).thenAnswer(i->i.getArgument(0));CourseAssociationRequestDto r=new CourseAssociationRequestDto();r.setRequestedRole("  ");r.setMessage("  ");var result=service.submitAssociationRequest(actor(),9,r);assertNull(result.getMessage());assertEquals(AssociationRequestStatus.PENDING,result.getStatus());verify(requests).save(any(CourseAssociationRequest.class));}
    @Test void nullCourseIdFailsBeforeRepositoryLookup(){assertEquals("Valid courseId is required",assertThrows(IllegalArgumentException.class,()->service.submitAssociationRequest(actor(),null,null)).getMessage());verifyNoInteractions(courses,requests);}

}
