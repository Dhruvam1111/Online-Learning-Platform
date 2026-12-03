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
class CourseAssociationServiceBatch220Test {

    final CourseAssociationRequestRepository requests=mock(CourseAssociationRequestRepository.class);final CourseInstructorRepository associations=mock(CourseInstructorRepository.class);final CourseRepository courses=mock(CourseRepository.class);final EmailService email=mock(EmailService.class);final CourseAssociationService service=new CourseAssociationService(requests,associations,courses,mock(UserRepository.class),email);
    User instructor(){User u=new User();u.setId(220);u.setRole("instructor");u.setAccountStatus("active");return u;}
    @Test void missingAssociationsAndRequestsDoNotPreventDiscovery(){User u=instructor();Course c=new Course();c.setId(221);c.setStatus((CourseStatus)null);when(courses.findByCourseStatusOrderByIdAsc(CourseStatus.PUBLISHED)).thenReturn(List.of(c));when(associations.findByInstructorId(220)).thenReturn(null);when(requests.findByInstructorIdOrderByCreatedAtDesc(220)).thenReturn(null);var result=service.searchAvailableCourses(u,"  ","  ");assertEquals(1,result.size());assertEquals("AVAILABLE",result.get(0).getAssociationStatus());assertNull(result.get(0).getOwnerInstructorId());assertNull(result.get(0).getStatus());}
    @Test void ignoresIncompleteAssociationsAndRequests(){User u=instructor();Course c=new Course();c.setId(221);c.setCategory("Networks");Course other=new Course();other.setId(222);CourseInstructor ci=mock(CourseInstructor.class);CourseInstructor noId=mock(CourseInstructor.class);when(noId.getCourse()).thenReturn(new Course());CourseAssociationRequest req=new CourseAssociationRequest();CourseAssociationRequest noCourseId=new CourseAssociationRequest();noCourseId.setCourse(new Course());CourseAssociationRequest rejected=new CourseAssociationRequest();rejected.setCourse(c);rejected.setStatus(AssociationRequestStatus.REJECTED);when(courses.findByCourseStatusOrderByIdAsc(CourseStatus.PUBLISHED)).thenReturn(List.of(c,other));when(associations.findByInstructorId(220)).thenReturn(Arrays.asList(null,ci,noId));when(requests.findByInstructorIdOrderByCreatedAtDesc(220)).thenReturn(Arrays.asList(null,req,noCourseId,rejected));var result=service.searchAvailableCourses(u,null,"Networks");assertEquals(1,result.size());assertEquals("REJECTED",result.get(0).getAssociationStatus());assertNull(result.get(0).getActiveRequestId());}
    @Test void missingNotificationRecipientIsIgnored(){User u=instructor();u.setEmail(null);org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"notifyInstructor",u,new Course(),AssociationRequestStatus.REJECTED,"reason");org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"notifyInstructor",(User)null,new Course(),AssociationRequestStatus.REJECTED,"reason");verifyNoInteractions(email);}
    @Test void notificationWithoutCourseUsesDefaultTitle(){User u=instructor();u.setEmail("instructor@example.test");u.setName("Instructor");org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"notifyInstructor",u,(Course)null,AssociationRequestStatus.APPROVED,"approved");verify(email).sendCourseAssociationDecisionEmail("instructor@example.test","Instructor","Course",AssociationRequestStatus.APPROVED,"approved");}

}
