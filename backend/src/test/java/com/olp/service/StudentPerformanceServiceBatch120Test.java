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
class StudentPerformanceServiceBatch120Test {

    @Test void overviewFiltersPublishedResultsByEnrolledCourse(){
        StudentPerformanceReadRepository read=mock(StudentPerformanceReadRepository.class);CourseProgressService progress=mock(CourseProgressService.class);
        StudentPerformanceService service=new StudentPerformanceService(read,mock(UserRepository.class),progress,mock(QuizAttemptAnswerRepository.class),mock(ExamAttemptAnswerRepository.class),mock(ExamQuestionRepository.class));
        User student=new User();student.setId(1);student.setRole("student");Course course=new Course();course.setId(2);course.setTitle("Networks");Course other=new Course();other.setId(3);other.setTitle("Math");
        when(read.enrollments(1)).thenReturn(List.of(new Enrollment(student,course),new Enrollment(student,other)));
        when(progress.getCourseProgress(1,2)).thenReturn(new CourseProgressResponse(2,3,4,75.0,List.of(1,2,3)));when(progress.getCourseProgress(1,3)).thenReturn(new CourseProgressResponse(3,1,4,25.0,List.of(4)));
        Assignment assignment=new Assignment();assignment.setId(4);assignment.setTitle("Lab");assignment.setCourse(course);assignment.setMaxMarks(new java.math.BigDecimal("10"));assignment.setResultsPublished(true);assignment.setResultsWithheld(false);
        AssignmentSubmission submission=new AssignmentSubmission();submission.setId(5);submission.setAssignment(assignment);submission.setAwardedMarks(new java.math.BigDecimal("8"));submission.setSubmittedAt(LocalDateTime.of(2026,1,1,10,0));submission.setIsPublished(true);
        when(read.assignments(1)).thenReturn(List.of(submission));
        StudentPerformanceDtos.Overview overview=service.overview(student);
        assertEquals(2,overview.enrolledCourseCount());assertEquals(1,overview.publishedResultCount());assertEquals(50.0,overview.averageCourseCompletionPercentage().doubleValue(),0.001);assertEquals(1,overview.courses().get(0).publishedResultCount());assertEquals(0,overview.courses().get(1).publishedResultCount());assertEquals(80.0,overview.courses().get(0).averageAssessmentPercentage().doubleValue(),0.001);assertNull(overview.courses().get(1).averageAssessmentPercentage());
    }

}
