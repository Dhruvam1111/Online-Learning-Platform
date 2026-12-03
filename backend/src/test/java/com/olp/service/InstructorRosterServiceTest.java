package com.olp.service;

import com.olp.entity.*;
import com.olp.repository.*;
import com.olp.exception.*;
import com.olp.dto.*;
import org.junit.jupiter.api.*;
import org.springframework.data.domain.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import java.time.LocalDateTime;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InstructorRosterServiceTest {
    EnrollmentRepository enrollments=mock(EnrollmentRepository.class);
    CourseRepository courses=mock(CourseRepository.class);
    CourseInstructorRepository instructors=mock(CourseInstructorRepository.class);
    LessonRepository lessons=mock(LessonRepository.class);
    LessonProgressRepository lessonProgress=mock(LessonProgressRepository.class);
    LectureRepository lectures=mock(LectureRepository.class);
    LectureProgressRepository lectureProgress=mock(LectureProgressRepository.class);
    CertificateRepository certificates=mock(CertificateRepository.class);
    UserRepository users=mock(UserRepository.class);
    JdbcTemplate jdbc=mock(JdbcTemplate.class);
    InstructorRosterService service=new InstructorRosterService(enrollments,courses,instructors,lessons,lessonProgress,lectures,lectureProgress,certificates,users,jdbc);
    User owner=user(1,"instructor");
    Course course=mock(Course.class);
    private User user(int id,String role) { User u=mock(User.class); when(u.getId()).thenReturn(id); when(u.getRole()).thenReturn(role); when(u.getName()).thenReturn("User "+id); when(u.getEmail()).thenReturn("user"+id+"@example.test"); return u; }
    @BeforeEach void setup(){ when(course.getId()).thenReturn(10); when(course.getTitle()).thenReturn("Networks"); when(course.getInstructor()).thenReturn(owner); when(courses.findById(10)).thenReturn(Optional.of(course)); }
    @Test void resolvesPrincipalAndEmail(){ assertSame(owner,service.resolveUser(new UsernamePasswordAuthenticationToken(owner,null))); when(users.findByEmail("owner@example.test")).thenReturn(Optional.of(owner)); assertSame(owner,service.resolveUser(new UsernamePasswordAuthenticationToken("owner@example.test",null))); }
    @Test void rejectsMissingAuthentication(){ assertThrows(InvalidCredentialsException.class,()->service.resolveUser(null)); assertThrows(InvalidCredentialsException.class,()->service.resolveUser(mock(Authentication.class))); assertThrows(InvalidCredentialsException.class,()->service.resolveUser(new UsernamePasswordAuthenticationToken("missing",null))); }
    @Test void accessValidation(){ assertThrows(IllegalArgumentException.class,()->service.getRosterSummary(null,owner)); assertThrows(InvalidCredentialsException.class,()->service.getRosterSummary(10,null)); assertThrows(ResourceNotFoundException.class,()->service.getRosterSummary(99,owner)); assertThrows(AccessDeniedException.class,()->service.getRosterSummary(10,user(2,"student"))); }
    @Test void allowsCoInstructorAndAdmin(){ User co=user(2,"instructor"); when(instructors.existsByCourseIdAndInstructorId(10,2)).thenReturn(true); assertEquals(0,service.getRosterSummary(10,co).getTotalEnrolled()); assertEquals(0,service.getRosterSummary(10,user(3,"admin")).getTotalEnrolled()); assertEquals(0,service.getRosterSummary(10,user(4,"ROLE_ADMIN")).getTotalEnrolled()); }
    @Test void validatesPaginationAndDatabaseSorting(){ when(enrollments.findByCourseIdWithSearch(eq(10),anyString(),any(Pageable.class))).thenAnswer(i->Page.empty(i.getArgument(2))); for(String sort:Arrays.asList(null,"name","email","unknown")){ CourseRosterResponse r=service.getCourseRoster(10,null,-1,0,sort,"asc",owner); assertEquals(0,r.getPageNumber()); assertEquals(10,r.getPageSize()); assertTrue(r.getStudents().isEmpty()); } assertEquals(100,service.getCourseRoster(10," a ",1,150,"name","desc",owner).getPageSize()); }
    private Enrollment enrollment(User student,LocalDateTime at){ Enrollment e=mock(Enrollment.class); when(e.getStudent()).thenReturn(student); when(e.getEnrolledAt()).thenReturn(at); return e; }
    @Test void calculatesProgressAndSorts(){ User a=user(2,"student"), b=user(3,"student"), c=user(4,"student"); LocalDateTime recent=LocalDateTime.now().minusDays(1), old=recent.minusDays(60); List<Enrollment> all=List.of(enrollment(a,recent),enrollment(b,old),enrollment(c,null)); Lesson l=mock(Lesson.class); when(l.getId()).thenReturn(11); Lecture v=mock(Lecture.class); when(v.getId()).thenReturn(12); when(lessons.findByCourseId(10)).thenReturn(List.of(l)); when(lectures.findByCourseIdOrderByOrderIndexAsc(10)).thenReturn(List.of(v)); when(enrollments.findByCourseIdOrderByEnrolledAtDesc(10)).thenReturn(all); when(enrollments.findAllByCourseIdWithSearch(10,"")).thenReturn(all); when(lessonProgress.countCompletedByStudentIdAndLessonIds(2,Set.of(11))).thenReturn(1L); when(lectureProgress.countCompletedByStudentIdAndLectureIds(2,Set.of(12))).thenReturn(1L); when(lessonProgress.countCompletedByStudentIdAndLessonIds(3,Set.of(11))).thenReturn(1L); CourseRosterSummaryResponse s=service.getRosterSummary(10,owner); assertEquals(3,s.getTotalEnrolled()); assertEquals(1,s.getCompletedCount()); assertEquals(1,s.getInProgressCount()); assertEquals(1,s.getNotStartedCount()); assertEquals(50.0,s.getAverageProgressPercentage(),0.01); assertEquals(1,s.getActiveLast30DaysCount()); assertEquals(2,service.getCourseRoster(10,"",0,2,"progress","desc",owner).getStudents().size()); assertEquals(4,service.getCourseRoster(10,"",0,1,"progress","asc",owner).getStudents().get(0).getStudentId()); assertEquals(2,service.getCourseRoster(10,"",0,1,"lastActivity","desc",owner).getStudents().get(0).getStudentId()); assertEquals(4,service.getCourseRoster(10,"",0,1,"lastActivity","asc",owner).getStudents().get(0).getStudentId()); assertTrue(service.getCourseRoster(10,"",9,1,"progress","asc",owner).getStudents().isEmpty()); }
    @Test void noContentAndCertificate(){ User a=user(2,"student"); Enrollment e=enrollment(a,null); Certificate cert=mock(Certificate.class); when(cert.getStudent()).thenReturn(a); when(cert.getCertificateCode()).thenReturn("CERT-1"); when(certificates.findByCourseId(10)).thenReturn(List.of(cert,mock(Certificate.class))); List<Enrollment> all=List.of(e,mock(Enrollment.class)); when(enrollments.findByCourseIdOrderByEnrolledAtDesc(10)).thenReturn(all); when(enrollments.findByCourseIdWithSearch(eq(10),eq(""),any(Pageable.class))).thenAnswer(i->new PageImpl<>(all,i.getArgument(2),2)); CourseRosterResponse r=service.getCourseRoster(10,"",0,10,null,null,owner); assertEquals(1,r.getSummary().getCompletedCount()); assertEquals(1,r.getStudents().size()); assertEquals(0.0,r.getSummary().getAverageProgressPercentage(),0.01); }
}
