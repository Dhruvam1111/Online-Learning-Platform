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
class StudentStudyScheduleServiceBatch107Test {

    final StudentScheduleEnrollmentRepository studentEnrollments=mock(StudentScheduleEnrollmentRepository.class);
    final AssignmentRepository assignments=mock(AssignmentRepository.class);
    final ExamRepository exams=mock(ExamRepository.class);
    final QuizRepository quizzes=mock(QuizRepository.class);
    final LectureRepository lectures=mock(LectureRepository.class);
    final LectureProgressRepository progress=mock(LectureProgressRepository.class);
    final StudentStudyScheduleService service=new StudentStudyScheduleService(mock(UserRepository.class),mock(EnrollmentRepository.class),studentEnrollments,mock(CourseRepository.class),mock(StudentStudySessionRepository.class),assignments,exams,quizzes,lectures,progress,Clock.fixed(Instant.parse("2030-01-01T00:00:00Z"),ZoneOffset.UTC));
    final User student=new User(); final Course course=new Course(); final Authentication auth=mock(Authentication.class);
    final LocalDateTime now=LocalDateTime.of(2030,1,1,0,0);
    void setup(){student.setId(7);student.setRole("student");course.setId(9);course.setTitle("Course");when(auth.isAuthenticated()).thenReturn(true);when(auth.getPrincipal()).thenReturn(student);Enrollment e=new Enrollment(student,course);when(studentEnrollments.findByStudentId(7)).thenReturn(List.of(e));}
    Exam exam(int id,LocalDateTime start,String status){Exam e=new Exam();e.setId(id);e.setTitle("Exam "+id);e.setStartWindow(start);e.setStatus(status);return e;}
    Quiz quiz(int id,LocalDateTime end,QuizStatus status){Quiz q=new Quiz();q.setId(id);q.setTitle("Quiz "+id);q.setAvailableUntil(end);q.setStatus(status);return q;}
    Assignment assignment(int id,LocalDateTime deadline,String status){Assignment a=new Assignment();a.setId(id);a.setTitle("Assignment "+id);a.setDeadline(deadline);a.setStatus(status);return a;}
    Lecture lecture(int id){Lecture l=new Lecture();l.setId(id);l.setTitle("Lecture "+id);return l;}
    @Test void examAndQuizSuggestionsRespectWindowAndStatus(){setup();when(exams.findByCourseId(9)).thenReturn(List.of(exam(1,null,"published"),exam(2,now.minusDays(1),"published"),exam(3,now.plusDays(8),"published"),exam(4,now.plusDays(1),"draft"),exam(5,now.plusDays(2),"published")));when(quizzes.findByCourseIdOrderByCreatedAtDesc(9)).thenReturn(List.of(quiz(1,now,QuizStatus.DRAFT),quiz(2,null,QuizStatus.PUBLISHED),quiz(3,now.minusDays(1),QuizStatus.PUBLISHED),quiz(4,now.plusDays(8),QuizStatus.PUBLISHED),quiz(5,now.plusDays(1),QuizStatus.PUBLISHED)));List<StudySuggestionResponse> result=service.suggestions(auth,7);assertEquals(List.of("QUIZ","EXAM"),result.stream().map(StudySuggestionResponse::sourceType).toList());assertEquals(List.of(45,90),result.stream().map(StudySuggestionResponse::suggestedMinutes).toList());}
    @Test void assignmentsAndIncompleteLecturesAreFilteredAndLimited(){setup();when(assignments.findByCourseId(9)).thenReturn(List.of(assignment(1,null,"published"),assignment(2,now.minusDays(1),"published"),assignment(3,now.plusDays(8),"published"),assignment(4,now,"draft"),assignment(5,now,"published")));when(lectures.findByCourseIdOrderByOrderIndexAsc(9)).thenReturn(List.of(lecture(1),lecture(2),lecture(3),lecture(4),lecture(5)));when(progress.existsByStudentIdAndLectureId(7,1)).thenReturn(true);List<StudySuggestionResponse> result=service.suggestions(auth,7);assertEquals(List.of(5,2,3,4),result.stream().map(StudySuggestionResponse::sourceId).toList());assertEquals("ASSIGNMENT",result.get(0).sourceType());assertNull(result.get(3).dueAt());verify(progress,never()).existsByStudentIdAndLectureId(7,5);}
    @Test void inconsistentEnrollmentRecordsAreIgnored(){setup();User other=new User();other.setId(8);Enrollment noStudent=new Enrollment();Enrollment wrongStudent=new Enrollment(other,course);Enrollment noCourse=new Enrollment();noCourse.setStudent(student);Course unsaved=new Course();Enrollment noId=new Enrollment(student,unsaved);when(studentEnrollments.findByStudentId(7)).thenReturn(List.of(noStudent,wrongStudent,noCourse,noId));assertTrue(service.suggestions(auth,7).isEmpty());verifyNoInteractions(assignments,exams,quizzes,lectures);}
    @Test void upperDayLimitIsEnforced(){setup();assertEquals(400,assertThrows(ResponseStatusException.class,()->service.suggestions(auth,61)).getStatusCode().value());}

}
