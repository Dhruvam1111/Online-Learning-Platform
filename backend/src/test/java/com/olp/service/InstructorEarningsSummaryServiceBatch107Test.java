package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class InstructorEarningsSummaryServiceBatch107Test {

    final CourseRepository courses=mock(CourseRepository.class);
    final CourseInstructorRepository co=mock(CourseInstructorRepository.class);
    final InstructorEarningRepository earnings=mock(InstructorEarningRepository.class);
    final InstructorEarningsSummaryService service=new InstructorEarningsSummaryService(mock(PaymentRepository.class),earnings,courses,co,null,null,null,mock(UserRepository.class));
    User user(int id,String role){User u=new User();u.setId(id);u.setRole(role);u.setAccountStatus("active");return u;}
    Course course(int id){Course c=new Course();c.setId(id);return c;}
    @Test void inactiveInstructorCannotSeeEarnings(){User u=user(1,"instructor");u.setAccountStatus("suspended");assertThrows(AccessDeniedException.class,()->ReflectionTestUtils.invokeMethod(service,"validateRole",u));}
    @Test void explicitCourseRequiresOwnerOrCoInstructorUnlessAdmin(){Course c=course(8);c.setInstructor(user(2,"instructor"));when(courses.findById(8)).thenReturn(Optional.of(c));User outsider=user(1,"instructor");assertThrows(AccessDeniedException.class,()->ReflectionTestUtils.invokeMethod(service,"resolveAuthorizedCourseIds",outsider,8));assertEquals(Set.of(8),ReflectionTestUtils.invokeMethod(service,"resolveAuthorizedCourseIds",user(2,"instructor"),8));when(co.existsByCourseIdAndInstructorId(8,1)).thenReturn(true);assertEquals(Set.of(8),ReflectionTestUtils.invokeMethod(service,"resolveAuthorizedCourseIds",outsider,8));assertEquals(Set.of(8),ReflectionTestUtils.invokeMethod(service,"resolveAuthorizedCourseIds",user(5,"admin"),8));}
    @Test void adminCanAccessEveryCourse(){when(courses.findAll()).thenReturn(List.of(course(2),course(3)));assertEquals(Set.of(2,3),ReflectionTestUtils.invokeMethod(service,"resolveAuthorizedCourseIds",user(1,"admin"),(Integer)null));}
    @Test void instructorCourseSetCombinesAndDeduplicatesValidEntries(){Course a=course(2),b=course(3);CourseInstructor ci=new CourseInstructor();ci.setCourse(b);CourseInstructor duplicate=new CourseInstructor();duplicate.setCourse(a);CourseInstructor missing=new CourseInstructor();CourseInstructor unsaved=new CourseInstructor();unsaved.setCourse(new Course());when(courses.findByInstructorIdOrderByIdAsc(1)).thenReturn(Arrays.asList(null,new Course(),a));when(co.findByInstructorId(1)).thenReturn(Arrays.asList(null,missing,unsaved,duplicate,ci));assertEquals(Set.of(2,3),ReflectionTestUtils.invokeMethod(service,"resolveAuthorizedCourseIds",user(1,"instructor"),(Integer)null));}
    @Test void earningsMapIgnoresMalformedRowsAndKeepsFirstPaymentEntry(){Payment p=new Payment();p.setId(4);InstructorEarning first=new InstructorEarning();first.setPayment(p);InstructorEarning second=new InstructorEarning();second.setPayment(p);InstructorEarning noId=new InstructorEarning();noId.setPayment(new Payment());List<InstructorEarning> rows=Arrays.asList(null,new InstructorEarning(),noId,first,second);when(earnings.findAll()).thenReturn(rows);when(earnings.findByInstructorIdOrderByCreatedAtDesc(1)).thenReturn(rows);assertEquals(Map.of(4,first),ReflectionTestUtils.invokeMethod(service,"loadEarningMap",user(1,"admin"),(Integer)null));assertEquals(Map.of(4,first),ReflectionTestUtils.invokeMethod(service,"loadEarningMap",user(1,"instructor"),(Integer)null));}

}
